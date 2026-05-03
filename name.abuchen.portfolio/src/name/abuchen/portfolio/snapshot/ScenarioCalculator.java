package name.abuchen.portfolio.snapshot;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;

import name.abuchen.portfolio.model.ScenarioAsset;
import name.abuchen.portfolio.model.ScenarioDefinition;

/**
 * Calculates deterministic and Monte Carlo projections for a
 * {@link ScenarioDefinition}.
 *
 * <p>All monetary values in the result are in minor currency units (cents),
 * as {@code double} to avoid overflow during long multi-decade projections.
 *
 * <p>Thread safety: each call to {@link #calculate()} is independent. The
 * calculator is stateless after construction and may be called from any thread.
 */
public class ScenarioCalculator
{
    private final ScenarioDefinition scenario;

    public ScenarioCalculator(ScenarioDefinition scenario)
    {
        this.scenario = scenario;
    }

    public ScenarioProjectionResult calculate()
    {
        LocalDate start = scenario.getStartDate();
        LocalDate end = scenario.getEndDate();

        int n = monthsBetween(start, end) + 1;
        LocalDate[] dates = buildMonthlyDates(start, n);

        int assetCount = scenario.getAssets().size();
        double[][] detValues = new double[assetCount][n];
        double[] detTotal = new double[n];

        for (int a = 0; a < assetCount; a++)
            projectDeterministic(scenario.getAssets().get(a), dates, detValues[a]);

        for (int i = 0; i < n; i++)
            for (int a = 0; a < assetCount; a++)
                detTotal[i] += detValues[a][i];

        double[] p10 = null, p50 = null, p90 = null;
        if (scenario.getMonteCarloIterations() > 0)
        {
            double[][] simTotals = runMonteCarlo(detValues, dates, n, assetCount);
            p10 = computePercentile(simTotals, n, 0.10);
            p50 = computePercentile(simTotals, n, 0.50);
            p90 = computePercentile(simTotals, n, 0.90);
        }

        String[] names = scenario.getAssets().stream()
                        .map(ScenarioAsset::getName)
                        .toArray(String[]::new);

        return new ScenarioProjectionResult(dates, detValues, detTotal, p10, p50, p90, names);
    }

    // --- Deterministic projection ---

    private void projectDeterministic(ScenarioAsset asset, LocalDate[] dates, double[] out)
    {
        double value = asset.getInitialValueAmount();
        out[0] = value;

        switch (asset.getAssetType())
        {
            case FINANCIAL:
            case CASH:
                projectWithGrowthAndContribution(asset, out);
                break;

            case REAL_ESTATE:
                projectRealEstate(asset, out);
                break;

            case PENSION:
                projectPension(asset, dates, out);
                break;

            default:
                break;
        }
    }

    private void projectWithGrowthAndContribution(ScenarioAsset asset, double[] out)
    {
        double monthlyRate = toMonthlyRate(asset.getAnnualReturnRate());
        double contribution = asset.getMonthlyContributionAmount();

        for (int i = 1; i < out.length; i++)
            out[i] = out[i - 1] * (1.0 + monthlyRate) + contribution;
    }

    private void projectRealEstate(ScenarioAsset asset, double[] out)
    {
        double monthlyApprecRate = toMonthlyRate(asset.getAnnualReturnRate());
        double monthlyIncome = asset.getMonthlyRentalIncomeAmount() + asset.getMonthlyContributionAmount();

        for (int i = 1; i < out.length; i++)
            out[i] = out[i - 1] * (1.0 + monthlyApprecRate) + monthlyIncome;
    }

    private void projectPension(ScenarioAsset asset, LocalDate[] dates, double[] out)
    {
        // Pension accumulates received payments; property value stays at initialValue.
        double monthlyPension = asset.getMonthlyPensionAmount();
        LocalDate pensionStart = asset.getPensionStartDate();

        out[0] = asset.getInitialValueAmount();
        for (int i = 1; i < out.length; i++)
        {
            double income = (pensionStart != null && !dates[i].isBefore(pensionStart)) ? monthlyPension : 0.0;
            out[i] = out[i - 1] + income;
        }
    }

    // --- Monte Carlo simulation ---

    private double[][] runMonteCarlo(double[][] detValues, LocalDate[] dates, int n, int assetCount)
    {
        int iterations = scenario.getMonteCarloIterations();
        double[][] simTotals = new double[iterations][n];

        for (int k = 0; k < iterations; k++)
        {
            for (int a = 0; a < assetCount; a++)
            {
                ScenarioAsset asset = scenario.getAssets().get(a);

                if (!usesStochasticGrowth(asset))
                {
                    // CASH and PENSION are deterministic in all paths
                    for (int i = 0; i < n; i++)
                        simTotals[k][i] += detValues[a][i];
                    continue;
                }

                double monthlyMu = asset.getAnnualReturnRate() / 12.0;
                double monthlySigma = asset.getAnnualVolatility() / Math.sqrt(12.0);
                double drift = monthlyMu - 0.5 * monthlySigma * monthlySigma;
                double contribution = getMonthlyIncome(asset);

                double value = asset.getInitialValueAmount();
                simTotals[k][0] += value;

                for (int i = 1; i < n; i++)
                {
                    if (monthlySigma > 0.0)
                    {
                        double z = ThreadLocalRandom.current().nextGaussian();
                        value *= Math.exp(drift + monthlySigma * z);
                    }
                    else
                    {
                        value *= Math.exp(drift);
                    }
                    value += contribution;
                    simTotals[k][i] += value;
                }
            }
        }

        return simTotals;
    }

    private boolean usesStochasticGrowth(ScenarioAsset asset)
    {
        return asset.getAssetType() == ScenarioAsset.AssetType.FINANCIAL
                        || asset.getAssetType() == ScenarioAsset.AssetType.REAL_ESTATE;
    }

    private double getMonthlyIncome(ScenarioAsset asset)
    {
        if (asset.getAssetType() == ScenarioAsset.AssetType.REAL_ESTATE)
            return asset.getMonthlyRentalIncomeAmount() + asset.getMonthlyContributionAmount();
        return asset.getMonthlyContributionAmount();
    }

    private double[] computePercentile(double[][] simTotals, int n, double pct)
    {
        int iterations = simTotals.length;
        double[] result = new double[n];
        double[] column = new double[iterations];

        for (int i = 0; i < n; i++)
        {
            for (int k = 0; k < iterations; k++)
                column[k] = simTotals[k][i];
            Arrays.sort(column);
            result[i] = column[(int) (pct * (iterations - 1))];
        }

        return result;
    }

    // --- Helpers ---

    /**
     * Converts an annual rate (e.g. 0.07) to an equivalent monthly rate using
     * the compound formula: (1 + annual)^(1/12) - 1.
     */
    static double toMonthlyRate(double annualRate)
    {
        return Math.pow(1.0 + annualRate, 1.0 / 12.0) - 1.0;
    }

    /**
     * Returns the number of complete months between two dates (inclusive of the
     * start month, exclusive counting — e.g. Jan→Jan = 0, Jan→Feb = 1).
     */
    static int monthsBetween(LocalDate start, LocalDate end)
    {
        int years = end.getYear() - start.getYear();
        int months = end.getMonthValue() - start.getMonthValue();
        return years * 12 + months;
    }

    private static LocalDate[] buildMonthlyDates(LocalDate start, int n)
    {
        LocalDate[] dates = new LocalDate[n];
        for (int i = 0; i < n; i++)
            dates[i] = start.plusMonths(i);
        return dates;
    }
}
