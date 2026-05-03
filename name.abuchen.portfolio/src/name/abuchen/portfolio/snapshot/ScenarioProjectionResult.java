package name.abuchen.portfolio.snapshot;

import java.time.LocalDate;

/**
 * Immutable result of a scenario projection calculation. Never persisted —
 * always recomputed from the owning {@link name.abuchen.portfolio.model.ScenarioDefinition}.
 */
public final class ScenarioProjectionResult
{
    /** One entry per month from scenario start to end (inclusive). */
    private final LocalDate[] dates;

    /**
     * Deterministic asset values per month in minor currency units (cents).
     * First dimension: asset index (matches ScenarioDefinition.getAssets() order).
     * Second dimension: month index (matches dates[]).
     */
    private final double[][] deterministicValues;

    /** Sum of all asset values per month (deterministic). */
    private final double[] deterministicTotal;

    /** Monte Carlo 10th-percentile total per month. Null when MC is disabled. */
    private final double[] monteCarloP10;

    /** Monte Carlo 50th-percentile (median) total per month. Null when MC is disabled. */
    private final double[] monteCarloP50;

    /** Monte Carlo 90th-percentile total per month. Null when MC is disabled. */
    private final double[] monteCarloP90;

    /** Asset display names, same order as deterministicValues first dimension. */
    private final String[] assetNames;

    public ScenarioProjectionResult(LocalDate[] dates, double[][] deterministicValues, double[] deterministicTotal,
                    double[] monteCarloP10, double[] monteCarloP50, double[] monteCarloP90, String[] assetNames)
    {
        this.dates = dates;
        this.deterministicValues = deterministicValues;
        this.deterministicTotal = deterministicTotal;
        this.monteCarloP10 = monteCarloP10;
        this.monteCarloP50 = monteCarloP50;
        this.monteCarloP90 = monteCarloP90;
        this.assetNames = assetNames;
    }

    public LocalDate[] getDates()
    {
        return dates;
    }

    public double[][] getDeterministicValues()
    {
        return deterministicValues;
    }

    public double[] getDeterministicTotal()
    {
        return deterministicTotal;
    }

    public double[] getMonteCarloP10()
    {
        return monteCarloP10;
    }

    public double[] getMonteCarloP50()
    {
        return monteCarloP50;
    }

    public double[] getMonteCarloP90()
    {
        return monteCarloP90;
    }

    public String[] getAssetNames()
    {
        return assetNames;
    }

    public boolean hasMonteCarloData()
    {
        return monteCarloP50 != null;
    }
}
