package com.yppowers.client.render;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import java.util.ArrayDeque;
import java.util.Deque;

@Environment(EnvType.CLIENT)
public final class FrozenRenderContext {
    private static final ThreadLocal<Deque<Boolean>> STACK = ThreadLocal.withInitial(ArrayDeque::new);

    private FrozenRenderContext() {}

    /** Pushes a nested render context, restoring the previous frozen state on pop. */
    public static void pushFrozen(boolean value) {
        STACK.get().push(value);
    }

    /** Pops the current render context and removes the ThreadLocal when the outermost context ends. */
    public static void popFrozen() {
        Deque<Boolean> stack = STACK.get();
        if (!stack.isEmpty()) stack.pop();
        if (stack.isEmpty()) STACK.remove();
    }

    /** Legacy setter: replaces the current context value or creates one when empty. */
    public static void setFrozen(boolean value) {
        Deque<Boolean> stack = STACK.get();
        if (!stack.isEmpty()) stack.pop();
        stack.push(value);
    }

    public static boolean isFrozen() {
        Deque<Boolean> stack = STACK.get();
        return !stack.isEmpty() && Boolean.TRUE.equals(stack.peek());
    }
}
