// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.juanmacasado.musicvisualizer.hooks;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.fail;

import io.github.libxposed.api.XposedInterface.Chain;
import java.lang.reflect.Executable;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public final class InterceptorTest {
    private final List<String> events = new ArrayList<>();
    private final Interceptor.Observer before = (chain, error) -> events.add("before " + error);
    private final Interceptor.Observer after = (chain, error) -> events.add("after " + error);

    @Test
    public void returnsTheResultOfTheCallAndRunsItOnce() throws Throwable {
        Object result = new Object();
        assertSame(result, new Interceptor(before, after).intercept(new Call(result, null)));
        assertEquals(List.of("before null", "call", "after null"), events);
    }

    @Test
    public void theFirstObserverIsOptional() throws Throwable {
        new Interceptor(null, after).intercept(new Call(null, null));
        assertEquals(List.of("call", "after null"), events);
    }

    /** Vector tells SystemUI's own exceptions from the module's by identity. */
    @Test
    public void rethrowsTheVeryExceptionOfTheCall() throws Throwable {
        Exception thrown = new Exception("SystemUI");
        try {
            new Interceptor(before, after).intercept(new Call(null, thrown));
        } catch (Exception e) {
            assertSame(thrown, e);
            assertEquals(List.of("before null", "call", "after " + thrown), events);
            return;
        }
        fail("The exception did not reach the caller");
    }

    /** Only the plain proceed() is allowed: the module never changes an argument or the owner. */
    private final class Call implements Chain {
        private final Object result;
        private final Throwable error;

        Call(Object result, Throwable error) {
            this.result = result;
            this.error = error;
        }

        @Override
        public Object proceed() throws Throwable {
            events.add("call");
            if (error != null) throw error;
            return result;
        }

        @Override
        public Object proceed(Object[] args) {
            throw new AssertionError();
        }

        @Override
        public Object proceedWith(Object thisObject) {
            throw new AssertionError();
        }

        @Override
        public Object proceedWith(Object thisObject, Object[] args) {
            throw new AssertionError();
        }

        @Override
        public Executable getExecutable() {
            throw new AssertionError();
        }

        @Override
        public Object getThisObject() {
            return this;
        }

        @Override
        public List<Object> getArgs() {
            return List.of();
        }

        @Override
        public Object getArg(int index) {
            throw new AssertionError();
        }
    }
}
