package me.desht.modularrouters.porting.capabilities;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public class LazyOptional<T> {
    private static final LazyOptional<Void> EMPTY = new LazyOptional<>(null);

    @Nullable
    private T value;
    private boolean isValid = true;

    private LazyOptional(@Nullable T value) {
        this.value = value;
    }

    @SuppressWarnings("unchecked")
    public static <T> LazyOptional<T> empty() {
        return (LazyOptional<T>) EMPTY;
    }

    public static <T> LazyOptional<T> of(@Nonnull Supplier<T> supplier) {
        T val = supplier.get();
        return val == null ? empty() : new LazyOptional<>(val);
    }

    public static <T> LazyOptional<T> ofNullable(@Nullable T value) {
        return value == null ? empty() : new LazyOptional<>(value);
    }

    public boolean isPresent() {
        return isValid && value != null;
    }

    public void ifPresent(Consumer<? super T> consumer) {
        if (isPresent()) {
            consumer.accept(value);
        }
    }

    public <U> LazyOptional<U> map(Function<? super T, ? extends U> mapper) {
        return isPresent() ? ofNullable(mapper.apply(value)) : empty();
    }

    public T orElse(T other) {
        return isPresent() ? value : other;
    }

    public T orElseGet(Supplier<? extends T> other) {
        return isPresent() ? value : other.get();
    }

    public <X extends Throwable> T orElseThrow(Supplier<? extends X> exceptionSupplier) throws X {
        if (isPresent()) return value;
        throw exceptionSupplier.get();
    }

    public Optional<T> resolve() {
        return isPresent() ? Optional.of(value) : Optional.empty();
    }

    public void invalidate() {
        isValid = false;
        value = null;
    }

    @SuppressWarnings("unchecked")
    public <X> LazyOptional<X> cast() {
        return (LazyOptional<X>) this;
    }
}
