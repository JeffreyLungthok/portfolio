package name.abuchen.portfolio.ui.wizards.scenario;

import org.eclipse.jface.wizard.Wizard;

import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.ScenarioDefinition;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.wizards.AbstractWizardPage;

public class NewScenarioWizard extends Wizard
{
    private final Client client;
    private final boolean isEdit;

    /** Working copy — applied to client only when performFinish() succeeds. */
    private final ScenarioDefinition workingCopy;

    /** The scenario actually saved to the client (available after finish). */
    private ScenarioDefinition savedScenario;

    private ScenarioBasicsPage basicsPage;
    private ScenarioAssetsPage assetsPage;
    private ScenarioSummaryPage summaryPage;

    /**
     * @param toEdit null to create a new scenario, non-null to edit an existing one
     */
    public NewScenarioWizard(Client client, ScenarioDefinition toEdit)
    {
        this.client = client;
        this.isEdit = toEdit != null;
        this.workingCopy = isEdit ? toEdit : new ScenarioDefinition();
        if (!isEdit)
            workingCopy.setCurrencyCode(client.getBaseCurrency());

        setWindowTitle(isEdit ? Messages.ScenarioWizardTitleEdit : Messages.ScenarioWizardTitleNew);
        setNeedsProgressMonitor(false);
    }

    @Override
    public void addPages()
    {
        basicsPage = new ScenarioBasicsPage(client, workingCopy);
        assetsPage = new ScenarioAssetsPage(workingCopy);
        summaryPage = new ScenarioSummaryPage(workingCopy);

        addPage(basicsPage);
        addPage(assetsPage);
        addPage(summaryPage);

        AbstractWizardPage.attachPageListenerTo(getContainer());
    }

    @Override
    public boolean canFinish()
    {
        // Allow finish from any page once basics are valid
        return basicsPage.isPageComplete();
    }

    @Override
    public boolean performFinish()
    {
        basicsPage.applyToScenario();
        assetsPage.applyToScenario();

        if (!isEdit)
            client.addScenario(workingCopy);
        else
            client.markDirty();

        savedScenario = workingCopy;
        return true;
    }

    /** Returns the scenario that was saved, or null if the wizard was cancelled. */
    public ScenarioDefinition getSavedScenario()
    {
        return savedScenario;
    }
}
