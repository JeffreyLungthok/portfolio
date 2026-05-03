package name.abuchen.portfolio.snapshot;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.lessThan;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.number.IsCloseTo.closeTo;

import java.time.LocalDate;

import org.junit.Test;

import name.abuchen.portfolio.model.ScenarioAsset;
import name.abuchen.portfolio.model.ScenarioAsset.AssetType;
import name.abuchen.portfolio.model.ScenarioDefinition;

public class ScenarioCalculatorTest
{
    private static final double TOLERANCE = 0.01; // 1 cent in minor units

    // -----------------------------------------------------------------------
    // 1. Single CASH asset, 12 % p.a., 12 months, no contributions
    //    Expected: value[12] ≈ initialValue × 1.01^12  (but using compound monthly)
    // -----------------------------------------------------------------------
    @Test
    public void testDeterministicCashGrowth()
    {
        var scenario = buildScenario(12);
        var asset = buildAsset("Savings", AssetType.CASH, 100_00L, 0.12, 0.0, 0, 0, 0, null);
        scenario.addAsset(asset);

        var result = new ScenarioCalculator(scenario).calculate();

        double expected = 100_00 * Math.pow(ScenarioCalculator.toMonthlyRate(0.12) + 1.0, 12);
        assertThat(result.getDeterministicTotal()[12], closeTo(expected, TOLERANCE));
    }

    // -----------------------------------------------------------------------
    // 2. FINANCIAL asset with monthly contribution — future value of annuity
    //    FV = P*(1+r)^n + C*((1+r)^n - 1)/r
    // -----------------------------------------------------------------------
    @Test
    public void testDeterministicFinancialWithContribution()
    {
        var scenario = buildScenario(12);
        long initial = 1000_00L;
        long monthly = 100_00L;
        double annual = 0.12;
        var asset = buildAsset("ETF", AssetType.FINANCIAL, initial, annual, 0.0, monthly, 0, 0, null);
        scenario.addAsset(asset);

        var result = new ScenarioCalculator(scenario).calculate();

        double r = ScenarioCalculator.toMonthlyRate(annual);
        double expectedFV = initial * Math.pow(1 + r, 12) + monthly * (Math.pow(1 + r, 12) - 1) / r;
        assertThat(result.getDeterministicTotal()[12], closeTo(expectedFV, TOLERANCE));
    }

    // -----------------------------------------------------------------------
    // 3. PENSION — months before start = 0, income starts on pensionStartDate
    // -----------------------------------------------------------------------
    @Test
    public void testPensionStartDate()
    {
        var scenario = buildScenario(6);
        LocalDate start = scenario.getStartDate();
        LocalDate pensionStart = start.plusMonths(3); // starts at month index 3
        long monthly = 500_00L;
        var asset = buildAsset("Pension", AssetType.PENSION, 0L, 0.0, 0.0, 0, 0, monthly, pensionStart);
        scenario.addAsset(asset);

        var result = new ScenarioCalculator(scenario).calculate();
        double[] values = result.getDeterministicValues()[0];

        assertThat(values[0], closeTo(0.0, TOLERANCE));
        assertThat(values[1], closeTo(0.0, TOLERANCE));
        assertThat(values[2], closeTo(0.0, TOLERANCE));
        // month 3 = pensionStart → first payment
        assertThat(values[3], closeTo(monthly, TOLERANCE));
        assertThat(values[4], closeTo(monthly * 2, TOLERANCE));
        assertThat(values[6], closeTo(monthly * 4, TOLERANCE));
    }

    // -----------------------------------------------------------------------
    // 4. Multi-asset: total == sum of individual arrays at every index
    // -----------------------------------------------------------------------
    @Test
    public void testDeterministicTotalIsSumOfAssets()
    {
        var scenario = buildScenario(24);
        scenario.addAsset(buildAsset("ETF", AssetType.FINANCIAL, 10000_00L, 0.07, 0.15, 200_00L, 0, 0, null));
        scenario.addAsset(buildAsset("Cash", AssetType.CASH, 5000_00L, 0.03, 0.0, 50_00L, 0, 0, null));

        var result = new ScenarioCalculator(scenario).calculate();
        double[][] det = result.getDeterministicValues();
        double[] total = result.getDeterministicTotal();

        for (int i = 0; i < result.getDates().length; i++)
            assertThat("month " + i, total[i], closeTo(det[0][i] + det[1][i], TOLERANCE));
    }

    // -----------------------------------------------------------------------
    // 5. Monte Carlo with sigma=0 → P50 ≈ deterministic total
    // -----------------------------------------------------------------------
    @Test
    public void testMonteCarloZeroVolatilityMatchesDeterministic()
    {
        var scenario = buildScenario(12);
        scenario.setMonteCarloIterations(500);
        scenario.addAsset(buildAsset("ETF", AssetType.FINANCIAL, 10000_00L, 0.07, 0.0, 0, 0, 0, null));

        var result = new ScenarioCalculator(scenario).calculate();

        double[] det = result.getDeterministicTotal();
        double[] p50 = result.getMonteCarloP50();

        for (int i = 0; i < det.length; i++)
            assertThat("month " + i, p50[i], closeTo(det[i], det[i] * 0.001 + TOLERANCE));
    }

    // -----------------------------------------------------------------------
    // 6. Monte Carlo with sigma>0 → P10 < P50 < P90 at end
    // -----------------------------------------------------------------------
    @Test
    public void testMonteCarloPercentilesOrdered()
    {
        var scenario = buildScenario(60);
        scenario.setMonteCarloIterations(1000);
        scenario.addAsset(buildAsset("ETF", AssetType.FINANCIAL, 10000_00L, 0.07, 0.20, 0, 0, 0, null));

        var result = new ScenarioCalculator(scenario).calculate();
        int last = result.getDates().length - 1;

        assertThat(result.getMonteCarloP10()[last], lessThan(result.getMonteCarloP50()[last]));
        assertThat(result.getMonteCarloP50()[last], lessThan(result.getMonteCarloP90()[last]));
    }

    // -----------------------------------------------------------------------
    // 7. dates.length == monthsBetween(start, end) + 1
    // -----------------------------------------------------------------------
    @Test
    public void testDateArrayLength()
    {
        var scenario = buildScenario(36);
        scenario.addAsset(buildAsset("ETF", AssetType.FINANCIAL, 1000_00L, 0.07, 0.0, 0, 0, 0, null));

        var result = new ScenarioCalculator(scenario).calculate();

        int expected = ScenarioCalculator.monthsBetween(scenario.getStartDate(), scenario.getEndDate()) + 1;
        assertThat(result.getDates().length, is(expected));
        assertThat(result.getDates().length, is(37));
    }

    // -----------------------------------------------------------------------
    // 8. monteCarloIterations == 0 → MC arrays are null
    // -----------------------------------------------------------------------
    @Test
    public void testNoMonteCarloWhenIterationsZero()
    {
        var scenario = buildScenario(12);
        scenario.setMonteCarloIterations(0);
        scenario.addAsset(buildAsset("ETF", AssetType.FINANCIAL, 1000_00L, 0.07, 0.15, 0, 0, 0, null));

        var result = new ScenarioCalculator(scenario).calculate();

        assertThat(result.getMonteCarloP10(), nullValue());
        assertThat(result.getMonteCarloP50(), nullValue());
        assertThat(result.getMonteCarloP90(), nullValue());
        assertThat(result.getDeterministicTotal(), notNullValue());
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private ScenarioDefinition buildScenario(int months)
    {
        var s = new ScenarioDefinition();
        s.setName("Test");
        s.setStartDate(LocalDate.of(2024, 1, 1));
        s.setEndDate(LocalDate.of(2024, 1, 1).plusMonths(months));
        s.setMonteCarloIterations(0);
        return s;
    }

    private ScenarioAsset buildAsset(String name, AssetType type, long initial, double annualReturn,
                    double annualVol, long monthlyCont, long monthlyRental, long monthlyPension,
                    LocalDate pensionStart)
    {
        var a = new ScenarioAsset();
        a.setName(name);
        a.setAssetType(type);
        a.setInitialValueAmount(initial);
        a.setAnnualReturnRate(annualReturn);
        a.setAnnualVolatility(annualVol);
        a.setMonthlyContributionAmount(monthlyCont);
        a.setMonthlyRentalIncomeAmount(monthlyRental);
        a.setMonthlyPensionAmount(monthlyPension);
        a.setPensionStartDate(pensionStart);
        return a;
    }
}
