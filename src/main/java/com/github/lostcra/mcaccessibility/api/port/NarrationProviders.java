package com.github.lostcra.mcaccessibility.api.port;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Collects add-on providers without depending on Minecraft classes or a loader.
 * The port supplies its screen, item, stack, text and label types and calls this
 * registry on its client thread. A broken provider is disabled for this registry.
 */
public final class NarrationProviders<S, I, T, C, L> {
    private final List<ScreenProvider<S, C>> screens = new ArrayList<>();
    private final List<ScreenProvider<S, List<L>>> labels = new ArrayList<>();
    private final Map<I, List<Provider<T, C>>> items = new HashMap<>();
    private final Function<T, T> copyStack;
    private final BiConsumer<String, Throwable> reportFailure;

    public NarrationProviders(Function<T, T> copyStack, BiConsumer<String, Throwable> reportFailure) {
        this.copyStack = Objects.requireNonNull(copyStack, "copyStack");
        this.reportFailure = Objects.requireNonNull(reportFailure, "reportFailure");
    }

    /** Keeps registrations only if the add-on returns normally. */
    public void register(String owner, Consumer<Registration> initialize) {
        Registration registration = new Registration(Objects.requireNonNull(owner, "owner"));
        try {
            initialize.accept(registration);
            screens.addAll(registration.screens);
            labels.addAll(registration.labels);
            registration.items.forEach((item, providers) ->
                    items.computeIfAbsent(item, unused -> new ArrayList<>()).addAll(providers));
        } catch (RuntimeException | LinkageError error) {
            reportFailure.accept(owner, error);
        } finally {
            registration.open = false;
            registration.screens.clear();
            registration.labels.clear();
            registration.items.clear();
        }
    }

    public List<C> screenNarration(S screen) {
        return collectScreen(screens, screen);
    }

    public List<L> screenLabels(S screen) {
        List<L> result = new ArrayList<>();
        for (List<L> batch : collectScreen(labels, screen)) result.addAll(batch);
        return result;
    }

    public List<C> itemNarration(I item, T stack) {
        List<C> result = new ArrayList<>();
        List<Provider<T, C>> providers = items.get(item);
        if (providers != null) {
            for (Provider<T, C> provider : providers) {
                if (!provider.failed) {
                    C text = provider.read(copyStack.apply(stack), reportFailure);
                    if (text != null) result.add(text);
                }
            }
        }
        return result;
    }

    private <R> List<R> collectScreen(List<ScreenProvider<S, R>> providers, S screen) {
        List<R> result = new ArrayList<>();
        for (ScreenProvider<S, R> provider : providers) {
            if (provider.type.isInstance(screen)) {
                R value = provider.provider.read(screen, reportFailure);
                if (value != null) result.add(value);
            }
        }
        return result;
    }

    /** Registration callback scoped to one add-on. */
    public final class Registration {
        private final String owner;
        private final List<ScreenProvider<S, C>> screens = new ArrayList<>();
        private final List<ScreenProvider<S, List<L>>> labels = new ArrayList<>();
        private final Map<I, List<Provider<T, C>>> items = new HashMap<>();
        private boolean open = true;

        private Registration(String owner) {
            this.owner = owner;
        }

        public <U extends S> void screenNarration(Class<U> type, Function<U, C> provider) {
            requireOpen();
            Objects.requireNonNull(provider, "provider");
            screens.add(new ScreenProvider<>(type, new Provider<>(owner, screen -> provider.apply(type.cast(screen)))));
        }

        public <U extends S> void screenLabels(Class<U> type, Function<U, List<L>> provider) {
            requireOpen();
            Objects.requireNonNull(provider, "provider");
            labels.add(new ScreenProvider<>(type, new Provider<>(owner, screen -> {
                List<L> result = provider.apply(type.cast(screen));
                if (result == null) return null;
                List<L> snapshot = new ArrayList<>(result);
                snapshot.forEach(label -> Objects.requireNonNull(label, "label"));
                return snapshot;
            })));
        }

        public void itemNarration(I item, Function<T, C> provider) {
            requireOpen();
            items.computeIfAbsent(Objects.requireNonNull(item, "item"), unused -> new ArrayList<>())
                    .add(new Provider<>(owner, Objects.requireNonNull(provider, "provider")));
        }

        private void requireOpen() {
            if (!open) throw new IllegalStateException("Providers must be registered during add-on initialization");
        }
    }

    private static final class ScreenProvider<S, R> {
        private final Class<? extends S> type;
        private final Provider<S, R> provider;

        private ScreenProvider(Class<? extends S> type, Provider<S, R> provider) {
            this.type = Objects.requireNonNull(type, "type");
            this.provider = provider;
        }
    }

    private static final class Provider<T, R> {
        private final String owner;
        private final Function<T, R> function;
        private boolean failed;

        private Provider(String owner, Function<T, R> function) {
            this.owner = owner;
            this.function = function;
        }

        private R read(T value, BiConsumer<String, Throwable> reportFailure) {
            if (failed) return null;
            try {
                return function.apply(value);
            } catch (RuntimeException | LinkageError error) {
                failed = true;
                reportFailure.accept(owner, error);
                return null;
            }
        }
    }
}
