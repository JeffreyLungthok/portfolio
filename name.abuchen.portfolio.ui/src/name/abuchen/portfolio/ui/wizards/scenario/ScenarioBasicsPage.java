package name.abuchen.portfolio.ui.wizards.scenario;

import java.time.LocalDate;

import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;

import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.ScenarioDefinition;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.wizards.AbstractWizardPage;
import name.abuchen.portfolio.util.TextUtil;

/* package */ class ScenarioBasicsPage extends AbstractWizardPage
{
    private static final int[] MC_ITERATIONS = { 0, 500, 1000, 5000 };

    private final Client client;
    private final ScenarioDefinition scenario;

    private Text nameText;
    private Text noteText;
    private Text startYearText;
    private Text endYearText;
    private Combo mcCombo;

    protected ScenarioBasicsPage(Client client, ScenarioDefinition scenario)
    {
        super("ScenarioBasicsPage"); //$NON-NLS-1$
        this.client = client;
        this.scenario = scenario;
        setTitle(Messages.ScenarioWizardBasicsTitle);
        setDescription(Messages.ScenarioWizardBasicsDescription);
    }

    @Override
    public void createControl(Composite parent)
    {
        Composite container = new Composite(parent, SWT.NONE);
        GridLayoutFactory.fillDefaults().numColumns(2).margins(10, 10).spacing(5, 5).applyTo(container);

        // Name
        new Label(container, SWT.NONE).setText(Messages.ColumnName);
        nameText = new Text(container, SWT.BORDER);
        GridDataFactory.fillDefaults().grab(true, false).applyTo(nameText);
        nameText.addModifyListener(e -> validate());

        // Note
        new Label(container, SWT.NONE).setText(Messages.ColumnNote);
        noteText = new Text(container, SWT.BORDER | SWT.MULTI | SWT.WRAP);
        GridDataFactory.fillDefaults().grab(true, false).hint(SWT.DEFAULT, 50).applyTo(noteText);

        // Start year
        new Label(container, SWT.NONE).setText(Messages.LabelScenarioStartYear);
        startYearText = new Text(container, SWT.BORDER);
        GridDataFactory.fillDefaults().hint(60, SWT.DEFAULT).applyTo(startYearText);
        startYearText.addModifyListener(e -> validate());

        // End year
        new Label(container, SWT.NONE).setText(Messages.LabelScenarioEndYear);
        endYearText = new Text(container, SWT.BORDER);
        GridDataFactory.fillDefaults().hint(60, SWT.DEFAULT).applyTo(endYearText);
        endYearText.addModifyListener(e -> validate());

        // Monte Carlo iterations
        new Label(container, SWT.NONE).setText(Messages.LabelScenarioMCIterations);
        mcCombo = new Combo(container, SWT.READ_ONLY | SWT.DROP_DOWN);
        mcCombo.setItems(Messages.LabelScenarioMCOff, "500", "1000", "5000"); //$NON-NLS-1$ //$NON-NLS-2$
        GridDataFactory.fillDefaults().applyTo(mcCombo);

        // Pre-fill from scenario
        nameText.setText(TextUtil.stripToEmpty(scenario.getName()));
        noteText.setText(TextUtil.stripToEmpty(scenario.getNote()));
        startYearText.setText(String.valueOf(scenario.getStartDate().getYear()));
        endYearText.setText(String.valueOf(scenario.getEndDate().getYear()));
        selectMCCombo(scenario.getMonteCarloIterations());

        setControl(container);
        validate();
    }

    private void selectMCCombo(int iterations)
    {
        for (int i = 0; i < MC_ITERATIONS.length; i++)
        {
            if (MC_ITERATIONS[i] == iterations)
            {
                mcCombo.select(i);
                return;
            }
        }
        mcCombo.select(2); // default: 1000
    }

    private void validate()
    {
        String name = nameText.getText().trim();
        if (name.isEmpty())
        {
            setErrorMessage(Messages.ScenarioErrorNameRequired);
            setPageComplete(false);
            return;
        }

        try
        {
            int startYear = Integer.parseInt(startYearText.getText().trim());
            int endYear = Integer.parseInt(endYearText.getText().trim());
            if (endYear <= startYear)
            {
                setErrorMessage(Messages.ScenarioErrorEndBeforeStart);
                setPageComplete(false);
                return;
            }
        }
        catch (NumberFormatException e)
        {
            setErrorMessage(Messages.ScenarioErrorInvalidYear);
            setPageComplete(false);
            return;
        }

        setErrorMessage(null);
        setPageComplete(true);
    }

    /** Applies user input back to the working scenario. */
    void applyToScenario()
    {
        scenario.setName(nameText.getText().trim());
        scenario.setNote(noteText.getText().trim());

        int startYear = Integer.parseInt(startYearText.getText().trim());
        int endYear = Integer.parseInt(endYearText.getText().trim());
        scenario.setStartDate(LocalDate.of(startYear, 1, 1));
        scenario.setEndDate(LocalDate.of(endYear, 12, 31));
        scenario.setCurrencyCode(client.getBaseCurrency());

        int selectedIndex = mcCombo.getSelectionIndex();
        scenario.setMonteCarloIterations(selectedIndex >= 0 ? MC_ITERATIONS[selectedIndex] : 1000);
    }
}
