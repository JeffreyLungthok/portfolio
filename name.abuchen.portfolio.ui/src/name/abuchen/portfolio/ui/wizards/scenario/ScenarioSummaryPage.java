package name.abuchen.portfolio.ui.wizards.scenario;

import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;

import name.abuchen.portfolio.model.ScenarioDefinition;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.snapshot.ScenarioCalculator;
import name.abuchen.portfolio.snapshot.ScenarioProjectionResult;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.wizards.AbstractWizardPage;

/* package */ class ScenarioSummaryPage extends AbstractWizardPage
{
    private final ScenarioDefinition scenario;

    private Label summaryLabel;

    protected ScenarioSummaryPage(ScenarioDefinition scenario)
    {
        super("ScenarioSummaryPage"); //$NON-NLS-1$
        this.scenario = scenario;
        setTitle(Messages.ScenarioWizardSummaryTitle);
        setDescription(Messages.ScenarioWizardSummaryDescription);
    }

    @Override
    public void createControl(Composite parent)
    {
        Composite container = new Composite(parent, SWT.NONE);
        GridLayoutFactory.fillDefaults().numColumns(1).margins(10, 10).applyTo(container);

        summaryLabel = new Label(container, SWT.WRAP);
        GridDataFactory.fillDefaults().grab(true, false).applyTo(summaryLabel);
        summaryLabel.setText(Messages.LabelScenarioSummaryCalculating);

        setControl(container);
        setPageComplete(true);
    }

    @Override
    public void setVisible(boolean visible)
    {
        super.setVisible(visible);
        if (visible)
            refreshSummary();
    }

    private void refreshSummary()
    {
        if (summaryLabel == null || summaryLabel.isDisposed())
            return;

        if (scenario.getAssets().isEmpty())
        {
            summaryLabel.setText(Messages.LabelScenarioSummaryNoAssets);
            return;
        }

        try
        {
            ScenarioProjectionResult result = new ScenarioCalculator(scenario).calculate();
            int last = result.getDates().length - 1;
            double finalValue = result.getDeterministicTotal()[last] / Values.Amount.divider();

            String text = String.format(Messages.LabelScenarioSummaryResult,
                            scenario.getName(),
                            scenario.getStartDate(),
                            scenario.getEndDate(),
                            scenario.getAssets().size(),
                            Values.Amount.format(Math.round(finalValue * Values.Amount.divider())));

            if (result.hasMonteCarloData())
            {
                double p10 = result.getMonteCarloP10()[last] / Values.Amount.divider();
                double p90 = result.getMonteCarloP90()[last] / Values.Amount.divider();
                text += "\n\n" + String.format(Messages.LabelScenarioSummaryMC, //$NON-NLS-1$
                                Values.Amount.format(Math.round(p10 * Values.Amount.divider())),
                                Values.Amount.format(Math.round(p90 * Values.Amount.divider())));
            }

            summaryLabel.setText(text);
        }
        catch (Exception e)
        {
            summaryLabel.setText(Messages.LabelScenarioSummaryError);
        }

        summaryLabel.getParent().layout(true, true);
    }
}
