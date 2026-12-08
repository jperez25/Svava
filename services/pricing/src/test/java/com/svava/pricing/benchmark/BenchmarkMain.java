package com.svava.pricing.benchmark;

import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.RunnerException;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;

/** Entry point for {@code exec:exec} in the {@code benchmark} profile; JMH forks its own JVMs from the test classpath. */
public final class BenchmarkMain {

    private BenchmarkMain() {
    }

    public static void main(String[] args) throws RunnerException {
        Options options = new OptionsBuilder().include(MathBenchmark.class.getSimpleName()).build();
        new Runner(options).run();
    }
}
