package com.svava.pricing.benchmark;

import com.svava.pricing.math.BlackScholes;
import com.svava.pricing.math.ImpliedVolatility;
import com.svava.pricing.math.NormalDistribution;
import com.svava.pricing.model.math.OptionRight;
import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

/**
 * JMH benchmark of the pure pricing math (no Spring, no I/O). Inputs live in state fields, not constants, so the JIT
 * cannot fold the calculation away; results go to the return value so JMH consumes them.
 * Run with {@code ./mvnw -pl services/pricing -Pbenchmark test-compile exec:exec} (see docs/design/progress.md).
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(1)
@State(Scope.Benchmark)
public class MathBenchmark {

    /** Moneyness bucket: spot against a strike of 100. */
    @Param({"60", "100", "160"})
    public double spot;

    public double strike = 100.0;
    public double years = 0.5;
    public double rate = 0.05;
    public double dividendYield = 0.01;
    public double volatility = 0.25;
    public double marketPrice;

    @Setup
    public void setUp() {
        marketPrice = BlackScholes.price(OptionRight.CALL, spot, strike, years, rate, dividendYield, volatility);
    }

    @Benchmark
    public double callPrice() {
        return BlackScholes.price(OptionRight.CALL, spot, strike, years, rate, dividendYield, volatility);
    }

    @Benchmark
    public double putPrice() {
        return BlackScholes.price(OptionRight.PUT, spot, strike, years, rate, dividendYield, volatility);
    }

    @Benchmark
    public Object greeks() {
        return BlackScholes.greeks(OptionRight.CALL, spot, strike, years, rate, dividendYield, volatility);
    }

    @Benchmark
    public Object impliedVolatility() {
        return ImpliedVolatility.solve(OptionRight.CALL, marketPrice, spot, strike, years, rate, dividendYield);
    }

    @Benchmark
    public double normalCdf() {
        return NormalDistribution.cdf((spot - strike) / 50.0);
    }
}
