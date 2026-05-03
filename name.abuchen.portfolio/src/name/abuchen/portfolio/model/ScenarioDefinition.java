package name.abuchen.portfolio.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class ScenarioDefinition implements Named
{
    private String uuid;
    private String name;
    private String note;

    private LocalDate startDate;
    private LocalDate endDate;

    /** Currency code for display (e.g. "EUR"). Defaults to client base currency. */
    private String currencyCode;

    /** Number of Monte Carlo iterations. 0 disables Monte Carlo. */
    private int monteCarloIterations = 1000;

    private List<ScenarioAsset> assets = new ArrayList<>();

    public ScenarioDefinition()
    {
        this.uuid = UUID.randomUUID().toString();
        this.startDate = LocalDate.now();
        this.endDate = LocalDate.now().plusYears(30);
    }

    public String getUuid()
    {
        return uuid;
    }

    @Override
    public String getName()
    {
        return name;
    }

    @Override
    public void setName(String name)
    {
        this.name = name;
    }

    public String getNote()
    {
        return note;
    }

    public void setNote(String note)
    {
        this.note = note;
    }

    public LocalDate getStartDate()
    {
        return startDate;
    }

    public void setStartDate(LocalDate startDate)
    {
        this.startDate = startDate;
    }

    public LocalDate getEndDate()
    {
        return endDate;
    }

    public void setEndDate(LocalDate endDate)
    {
        this.endDate = endDate;
    }

    public String getCurrencyCode()
    {
        return currencyCode;
    }

    public void setCurrencyCode(String currencyCode)
    {
        this.currencyCode = currencyCode;
    }

    public int getMonteCarloIterations()
    {
        return monteCarloIterations;
    }

    public void setMonteCarloIterations(int monteCarloIterations)
    {
        this.monteCarloIterations = monteCarloIterations;
    }

    public List<ScenarioAsset> getAssets()
    {
        return Collections.unmodifiableList(assets);
    }

    public void addAsset(ScenarioAsset asset)
    {
        assets.add(asset);
    }

    public void removeAsset(ScenarioAsset asset)
    {
        assets.remove(asset);
    }
}
