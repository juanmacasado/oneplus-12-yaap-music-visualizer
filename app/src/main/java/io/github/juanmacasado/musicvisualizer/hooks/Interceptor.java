// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.juanmacasado.musicvisualizer.hooks;

import io.github.libxposed.api.XposedInterface.Chain;
import io.github.libxposed.api.XposedInterface.Hooker;

/**
 * Watches a SystemUI call without changing it: the call always goes ahead once, with its own
 * arguments, and its result or exception reaches the caller untouched.
 */
final class Interceptor implements Hooker {
    interface Observer {
        /**
         * @param chain only valid during this call; do not keep it
         * @param error what the call threw, or null when it returned or has not run yet
         */
        void observe(Chain chain, Throwable error);
    }

    private final Observer before, after;

    /**
     * @param before runs before the call, or null
     */
    Interceptor(Observer before, Observer after) {
        this.before = before;
        this.after = after;
    }

    @Override
    public Object intercept(Chain chain) throws Throwable {
        if (before != null) before.observe(chain, null);
        Object result;
        try {
            result = chain.proceed();
        } catch (Throwable error) {
            after.observe(chain, error);
            throw error;
        }
        after.observe(chain, null);
        return result;
    }
}
