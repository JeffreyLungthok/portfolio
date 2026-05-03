package name.abuchen.portfolio.ui.views.scenario;

import java.util.List;

import jakarta.inject.Inject;

import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.action.ToolBarManager;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.layout.TableColumnLayout;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnWeightData;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.wizard.WizardDialog;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CTabFolder;
import org.eclipse.swt.custom.CTabItem;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;

import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.ScenarioDefinition;
import name.abuchen.portfolio.snapshot.ScenarioCalculator;
import name.abuchen.portfolio.snapshot.ScenarioProjectionResult;
import name.abuchen.portfolio.ui.Images;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.editor.AbstractFinanceView;
import name.abuchen.portfolio.ui.util.ContextMenu;
import name.abuchen.portfolio.ui.util.SimpleAction;
import name.abuchen.portfolio.ui.views.panes.InformationPanePage;
import name.abuchen.portfolio.ui.wizards.scenario.NewScenarioWizard;

public class ScenarioPlanningView extends AbstractFinanceView
{
    @Inject
    private Client client;

    private TableViewer scenarioList;
    private ScenarioChartTab chartTab;
    private ScenarioTableTab tableTab;

    private ScenarioDefinition activeScenario;

    @Override
    protected String getDefaultTitle()
    {
        return Messages.LabelScenarioPlanning;
    }

    @Override
    protected void addButtons(ToolBarManager toolBar)
    {
        toolBar.add(new SimpleAction(Messages.ScenarioMenuNew, Images.VIEW_LINECHART,
                        a -> openNewScenarioWizard(null)));
    }

    @Override
    protected Control createBody(Composite parent)
    {
        SashForm sash = new SashForm(parent, SWT.HORIZONTAL);

        createScenarioList(sash);
        createDetailArea(sash);

        sash.setWeights(new int[] { 30, 70 });
        return sash;
    }

    private void createScenarioList(Composite parent)
    {
        Composite container = new Composite(parent, SWT.NONE);
        TableColumnLayout layout = new TableColumnLayout();
        container.setLayout(layout);

        scenarioList = new TableViewer(container, SWT.FULL_SELECTION | SWT.BORDER);
        scenarioList.getTable().setHeaderVisible(false);
        scenarioList.getTable().setLinesVisible(false);
        scenarioList.setContentProvider(ArrayContentProvider.getInstance());

        TableViewerColumn nameCol = new TableViewerColumn(scenarioList, SWT.LEFT);
        nameCol.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return ((ScenarioDefinition) element).getName();
            }
        });
        layout.setColumnData(nameCol.getColumn(), new ColumnWeightData(100));

        scenarioList.addSelectionChangedListener(event -> {
            IStructuredSelection selection = scenarioList.getStructuredSelection();
            ScenarioDefinition selected = selection.isEmpty() ? null
                            : (ScenarioDefinition) selection.getFirstElement();
            setActiveScenario(selected);
        });

        new ContextMenu(scenarioList.getTable(), this::buildContextMenu).hook();

        scenarioList.setInput(client.getScenarios());
    }

    private void buildContextMenu(IMenuManager manager)
    {
        manager.add(new SimpleAction(Messages.ScenarioMenuNew,
                        a -> openNewScenarioWizard(null)));

        if (activeScenario != null)
        {
            manager.add(new Separator());
            manager.add(new SimpleAction(Messages.ScenarioMenuEdit,
                            a -> openNewScenarioWizard(activeScenario)));
            manager.add(new SimpleAction(Messages.ScenarioMenuDelete, a -> deleteActiveScenario()));
        }
    }

    private void createDetailArea(Composite parent)
    {
        CTabFolder folder = new CTabFolder(parent, SWT.BORDER);
        folder.setSimple(false);

        CTabItem chartItem = new CTabItem(folder, SWT.NONE);
        chartItem.setText(Messages.LabelScenarioChart);
        chartTab = new ScenarioChartTab();
        chartItem.setControl(chartTab.createControl(folder));

        CTabItem tableItem = new CTabItem(folder, SWT.NONE);
        tableItem.setText(Messages.LabelScenarioTable);
        tableTab = new ScenarioTableTab();
        tableItem.setControl(tableTab.createControl(folder));

        folder.setSelection(0);
    }

    private void openNewScenarioWizard(ScenarioDefinition toEdit)
    {
        NewScenarioWizard wizard = new NewScenarioWizard(client, toEdit);
        WizardDialog dialog = new WizardDialog(getActiveShell(), wizard);
        if (dialog.open() == WizardDialog.OK)
        {
            scenarioList.setInput(client.getScenarios());
            if (wizard.getSavedScenario() != null)
            {
                scenarioList.setSelection(new StructuredSelection(wizard.getSavedScenario()));
                setActiveScenario(wizard.getSavedScenario());
            }
        }
    }

    private void deleteActiveScenario()
    {
        if (activeScenario == null)
            return;

        boolean confirmed = MessageDialog.openConfirm(getActiveShell(),
                        Messages.ScenarioMenuDelete,
                        Messages.ScenarioDeleteConfirmation);
        if (!confirmed)
            return;

        client.removeScenario(activeScenario);
        activeScenario = null;
        scenarioList.setInput(client.getScenarios());
        setActiveScenario(null);
    }

    private void setActiveScenario(ScenarioDefinition scenario)
    {
        this.activeScenario = scenario;

        ScenarioProjectionResult result = null;
        if (scenario != null && !scenario.getAssets().isEmpty())
            result = new ScenarioCalculator(scenario).calculate();

        chartTab.setResult(result, scenario);
        tableTab.setResult(result, scenario);

        setInformationPaneInput(scenario);
    }

    @Override
    public void notifyModelUpdated()
    {
        scenarioList.setInput(client.getScenarios());
        if (activeScenario != null)
            setActiveScenario(activeScenario);
    }

    @Override
    protected void addPanePages(List<InformationPanePage> pages)
    {
        super.addPanePages(pages);
        pages.add(make(ScenarioYearlyBreakdownPane.class));
    }

    private Action createNewScenarioAction()
    {
        return new SimpleAction(Messages.ScenarioMenuNew, a -> openNewScenarioWizard(null));
    }
}
