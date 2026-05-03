package name.abuchen.portfolio.model;

import java.time.LocalDate;

public class ScenarioAsset
{
    public enum AssetType
    {
        FINANCIAL, CASH, REAL_ESTATE, PENSION
    }

    private String name;
    private AssetType assetType = AssetType.FINANCIAL;

    /** Initial value in base-currency minor units (cents). */
    private long initialValueAmount;
    private String currencyCode;

    /**
     * Expected annual return rate as a fraction (e.g. 0.07 = 7 %).
     * Also used as interest rate for CASH and appreciation rate for REAL_ESTATE.
     */
    private double annualReturnRate;

    /**
     * Annual volatility as a fraction (e.g. 0.15 = 15 %).
     * Only used by FINANCIAL and REAL_ESTATE assets in Monte Carlo simulation.
     */
    private double annualVolatility;

    /** Monthly contribution in minor units. Negative values = withdrawal. */
    private long monthlyContributionAmount;

    /** Monthly rental income in minor units (REAL_ESTATE only). */
    private long monthlyRentalIncomeAmount;

    /** Monthly pension payment in minor units (PENSION only). */
    private long monthlyPensionAmount;

    /** Date from which the pension starts being paid (PENSION only). */
    private LocalDate pensionStartDate;

    public ScenarioAsset()
    {
    }

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
    }

    public AssetType getAssetType()
    {
        return assetType;
    }

    public void setAssetType(AssetType assetType)
    {
        this.assetType = assetType;
    }

    public long getInitialValueAmount()
    {
        return initialValueAmount;
    }

    public void setInitialValueAmount(long initialValueAmount)
    {
        this.initialValueAmount = initialValueAmount;
    }

    public String getCurrencyCode()
    {
        return currencyCode;
    }

    public void setCurrencyCode(String currencyCode)
    {
        this.currencyCode = currencyCode;
    }

    public double getAnnualReturnRate()
    {
        return annualReturnRate;
    }

    public void setAnnualReturnRate(double annualReturnRate)
    {
        this.annualReturnRate = annualReturnRate;
    }

    public double getAnnualVolatility()
    {
        return annualVolatility;
    }

    public void setAnnualVolatility(double annualVolatility)
    {
        this.annualVolatility = annualVolatility;
    }

    public long getMonthlyContributionAmount()
    {
        return monthlyContributionAmount;
    }

    public void setMonthlyContributionAmount(long monthlyContributionAmount)
    {
        this.monthlyContributionAmount = monthlyContributionAmount;
    }

    public long getMonthlyRentalIncomeAmount()
    {
        return monthlyRentalIncomeAmount;
    }

    public void setMonthlyRentalIncomeAmount(long monthlyRentalIncomeAmount)
    {
        this.monthlyRentalIncomeAmount = monthlyRentalIncomeAmount;
    }

    public long getMonthlyPensionAmount()
    {
        return monthlyPensionAmount;
    }

    public void setMonthlyPensionAmount(long monthlyPensionAmount)
    {
        this.monthlyPensionAmount = monthlyPensionAmount;
    }

    public LocalDate getPensionStartDate()
    {
        return pensionStartDate;
    }

    public void setPensionStartDate(LocalDate pensionStartDate)
    {
        this.pensionStartDate = pensionStartDate;
    }
}
