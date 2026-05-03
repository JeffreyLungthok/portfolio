package name.abuchen.portfolio.ui.wizards.scenario;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.layout.TableColumnLayout;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnWeightData;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StackLayout;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;

import name.abuchen.portfolio.model.ScenarioAsset;
import name.abuchen.portfolio.model.ScenarioAsset.AssetType;
import name.abuchen.portfolio.model.ScenarioDefinition;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.wizards.AbstractWizardPage;

/* package */ class ScenarioAssetsPage extends AbstractWizardPage
{
    private final ScenarioDefinition scenario;

    // Working copy of the assets list (applied on finish)
    private final List<ScenarioAsset> workingAssets = new ArrayList<>();

    private TableViewer assetTable;

    // Detail area with StackLayout — one panel per asset type
    private StackLayout detailStack;
    private Composite detailContainer;
    private Composite financialPanel;
    private Composite cashPanel;
    private Composite realEstatePanel;
    private Composite pensionPanel;

    // Fields shared / per panel
    private Text assetNameText;
    private Text initialValueText;
    private Text annualReturnText;   // FINANCIAL / CASH / REAL_ESTATE
    private Text volatilityText;     // FINANCIAL / REAL_ESTATE
    private Text monthlyContribText; // FINANCIAL / CASH / REAL_ESTATE
    private Text rentalIncomeText;   // REAL_ESTATE
    private Text pensionAmountText;  // PENSION
    private Text pensionStartText;   // PENSION

    private ScenarioAsset selectedAsset;

    protected ScenarioAssetsPage(ScenarioDefinition scenario)
    {
        super("ScenarioAssetsPage"); //$NON-NLS-1$
        this.scenario = scenario;
        setTitle(Messages.ScenarioWizardAssetsTitle);
        setDescription(Messages.ScenarioWizardAssetsDescription);
        workingAssets.addAll(scenario.getAssets());
    }

    @Override
    public void createControl(Composite parent)
    {
        Composite container = new Composite(parent, SWT.NONE);
        GridLayoutFactory.fillDefaults().numColumns(1).margins(10, 10).applyTo(container);

        // Top: asset type buttons
        Composite buttonBar = new Composite(container, SWT.NONE);
        GridDataFactory.fillDefaults().grab(true, false).applyTo(buttonBar);
        buttonBar.setLayout(new FillLayout(SWT.HORIZONTAL));

        createAddButton(buttonBar, Messages.ScenarioAssetTypeFinancial, AssetType.FINANCIAL);
        createAddButton(buttonBar, Messages.ScenarioAssetTypeCash, AssetType.CASH);
        createAddButton(buttonBar, Messages.ScenarioAssetTypeRealEstate, AssetType.REAL_ESTATE);
        createAddButton(buttonBar, Messages.ScenarioAssetTypePension, AssetType.PENSION);

        Button removeBtn = new Button(buttonBar, SWT.PUSH);
        removeBtn.setText(Messages.ScenarioMenuDelete);
        removeBtn.addListener(SWT.Selection, e -> removeSelectedAsset());

        // Middle: asset table
        Composite tableContainer = new Composite(container, SWT.NONE);
        GridDataFactory.fillDefaults().grab(true, true).hint(SWT.DEFAULT, 120).applyTo(tableContainer);
        TableColumnLayout tableLayout = new TableColumnLayout();
        tableContainer.setLayout(tableLayout);

        assetTable = new TableViewer(tableContainer, SWT.FULL_SELECTION | SWT.BORDER);
        assetTable.getTable().setHeaderVisible(true);
        assetTable.getTable().setLinesVisible(true);
        assetTable.setContentProvider(ArrayContentProvider.getInstance());

        TableViewerColumn typeCol = new TableViewerColumn(assetTable, SWT.LEFT);
        typeCol.getColumn().setText(Messages.ColumnType);
        typeCol.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return assetTypeLabel(((ScenarioAsset) element).getAssetType());
            }
        });
        tableLayout.setColumnData(typeCol.getColumn(), new ColumnWeightData(20, 80));

        TableViewerColumn nameCol = new TableViewerColumn(assetTable, SWT.LEFT);
        nameCol.getColumn().setText(Messages.ColumnName);
        nameCol.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return ((ScenarioAsset) element).getName();
            }
        });
        tableLayout.setColumnData(nameCol.getColumn(), new ColumnWeightData(40, 120));

        TableViewerColumn valueCol = new TableViewerColumn(assetTable, SWT.RIGHT);
        valueCol.getColumn().setText(Messages.ColumnInitialValue);
        valueCol.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                ScenarioAsset a = (ScenarioAsset) element;
                return a.getAssetType() == AssetType.PENSION
                                ? Values.Amount.format(a.getMonthlyPensionAmount()) + "/mo" //$NON-NLS-1$
                                : Values.Amount.format(a.getInitialValueAmount());
            }
        });
        tableLayout.setColumnData(valueCol.getColumn(), new ColumnWeightData(30, 100));

        assetTable.addSelectionChangedListener(e -> {
            IStructuredSelection sel = assetTable.getStructuredSelection();
            selectAsset(sel.isEmpty() ? null : (ScenarioAsset) sel.getFirstElement());
        });

        // Bottom: detail panels
        Group detailGroup = new Group(container, SWT.NONE);
        detailGroup.setText(Messages.LabelScenarioAssetDetails);
        GridDataFactory.fillDefaults().grab(true, false).applyTo(detailGroup);
        detailStack = new StackLayout();
        detailContainer = detailGroup;
        detailContainer.setLayout(detailStack);

        financialPanel = buildFinancialPanel(detailContainer);
        cashPanel = buildCashPanel(detailContainer);
        realEstatePanel = buildRealEstatePanel(detailContainer);
        pensionPanel = buildPensionPanel(detailContainer);

        detailStack.topControl = financialPanel;

        refreshTable();
        setControl(container);
        setPageComplete(true);
    }

    private void createAddButton(Composite parent, String label, AssetType type)
    {
        Button btn = new Button(parent, SWT.PUSH);
        btn.setText("+ " + label); //$NON-NLS-1$
        btn.addListener(SWT.Selection, e -> addAsset(type));
    }

    private Composite buildFinancialPanel(Composite parent)
    {
        Composite p = new Composite(parent, SWT.NONE);
        GridLayoutFactory.fillDefaults().numColumns(4).margins(5, 5).applyTo(p);

        assetNameText = addField(p, Messages.ColumnName);
        initialValueText = addField(p, Messages.ColumnInitialValue);
        annualReturnText = addField(p, Messages.LabelScenarioAnnualReturn);
        volatilityText = addField(p, Messages.LabelScenarioVolatility);
        monthlyContribText = addField(p, Messages.LabelScenarioMonthlyContrib);

        return p;
    }

    private Composite buildCashPanel(Composite parent)
    {
        Composite p = new Composite(parent, SWT.NONE);
        GridLayoutFactory.fillDefaults().numColumns(4).margins(5, 5).applyTo(p);
        // re-use same field references — only shown one panel at a time
        addField(p, Messages.ColumnName);
        addField(p, Messages.ColumnInitialValue);
        addField(p, Messages.LabelScenarioInterestRate);
        addField(p, Messages.LabelScenarioMonthlyContrib);
        return p;
    }

    private Composite buildRealEstatePanel(Composite parent)
    {
        Composite p = new Composite(parent, SWT.NONE);
        GridLayoutFactory.fillDefaults().numColumns(4).margins(5, 5).applyTo(p);
        addField(p, Messages.ColumnName);
        addField(p, Messages.ColumnInitialValue);
        addField(p, Messages.LabelScenarioAppreciation);
        addField(p, Messages.LabelScenarioRentalIncome);
        addField(p, Messages.LabelScenarioMonthlyContrib);
        return p;
    }

    private Composite buildPensionPanel(Composite parent)
    {
        Composite p = new Composite(parent, SWT.NONE);
        GridLayoutFactory.fillDefaults().numColumns(4).margins(5, 5).applyTo(p);
        addField(p, Messages.ColumnName);
        addField(p, Messages.LabelScenarioPensionAmount);
        addField(p, Messages.LabelScenarioPensionStart);
        return p;
    }

    private Text addField(Composite parent, String labelText)
    {
        new Label(parent, SWT.NONE).setText(labelText);
        Text text = new Text(parent, SWT.BORDER);
        GridDataFactory.fillDefaults().hint(80, SWT.DEFAULT).applyTo(text);
        text.addModifyListener(e -> applyFieldsToSelected());
        return text;
    }

    private void addAsset(AssetType type)
    {
        ScenarioAsset asset = new ScenarioAsset();
        asset.setAssetType(type);
        asset.setName(assetTypeLabel(type));
        workingAssets.add(asset);
        refreshTable();
        assetTable.setSelection(new org.eclipse.jface.viewers.StructuredSelection(asset));
        selectAsset(asset);
    }

    private void removeSelectedAsset()
    {
        if (selectedAsset == null)
            return;
        workingAssets.remove(selectedAsset);
        selectedAsset = null;
        refreshTable();
        detailStack.topControl = financialPanel;
        detailContainer.layout();
    }

    private void selectAsset(ScenarioAsset asset)
    {
        if (selectedAsset != null)
            applyFieldsToSelected();

        selectedAsset = asset;
        if (asset == null)
            return;

        // Switch detail panel
        switch (asset.getAssetType())
        {
            case CASH:
                detailStack.topControl = cashPanel;
                break;
            case REAL_ESTATE:
                detailStack.topControl = realEstatePanel;
                break;
            case PENSION:
                detailStack.topControl = pensionPanel;
                break;
            default:
                detailStack.topControl = financialPanel;
                break;
        }
        detailContainer.layout();

        // Fill fields from asset
        populateFields(asset);
    }

    private void populateFields(ScenarioAsset asset)
    {
        safeSet(assetNameText, asset.getName());
        safeSet(initialValueText, Values.Amount.format(asset.getInitialValueAmount()));
        safeSet(annualReturnText, formatPercent(asset.getAnnualReturnRate()));
        safeSet(volatilityText, formatPercent(asset.getAnnualVolatility()));
        safeSet(monthlyContribText, Values.Amount.format(asset.getMonthlyContributionAmount()));
        safeSet(rentalIncomeText, Values.Amount.format(asset.getMonthlyRentalIncomeAmount()));
        safeSet(pensionAmountText, Values.Amount.format(asset.getMonthlyPensionAmount()));
        safeSet(pensionStartText,
                        asset.getPensionStartDate() != null ? asset.getPensionStartDate().toString() : ""); //$NON-NLS-1$
    }

    private void applyFieldsToSelected()
    {
        if (selectedAsset == null)
            return;

        safeGetName(assetNameText, selectedAsset);

        switch (selectedAsset.getAssetType())
        {
            case FINANCIAL:
                selectedAsset.setInitialValueAmount(parseAmount(initialValueText));
                selectedAsset.setAnnualReturnRate(parsePercent(annualReturnText));
                selectedAsset.setAnnualVolatility(parsePercent(volatilityText));
                selectedAsset.setMonthlyContributionAmount(parseAmount(monthlyContribText));
                break;
            case CASH:
                selectedAsset.setInitialValueAmount(parseAmount(initialValueText));
                selectedAsset.setAnnualReturnRate(parsePercent(annualReturnText));
                selectedAsset.setMonthlyContributionAmount(parseAmount(monthlyContribText));
                break;
            case REAL_ESTATE:
                selectedAsset.setInitialValueAmount(parseAmount(initialValueText));
                selectedAsset.setAnnualReturnRate(parsePercent(annualReturnText));
                selectedAsset.setMonthlyRentalIncomeAmount(parseAmount(rentalIncomeText));
                selectedAsset.setMonthlyContributionAmount(parseAmount(monthlyContribText));
                break;
            case PENSION:
                selectedAsset.setMonthlyPensionAmount(parseAmount(pensionAmountText));
                selectedAsset.setPensionStartDate(parseDate(pensionStartText));
                break;
            default:
                break;
        }

        assetTable.refresh();
    }

    private void refreshTable()
    {
        assetTable.setInput(workingAssets);
        assetTable.refresh();
    }

    /** Applies working assets back to the scenario. Called by wizard on finish. */
    void applyToScenario()
    {
        if (selectedAsset != null)
            applyFieldsToSelected();

        // Replace scenario asset list with working copy
        for (ScenarioAsset a : new ArrayList<>(scenario.getAssets()))
            scenario.removeAsset(a);
        for (ScenarioAsset a : workingAssets)
            scenario.addAsset(a);
    }

    // -----------------------------------------------------------------------
    // Parse / format helpers
    // -----------------------------------------------------------------------

    private static String formatPercent(double rate)
    {
        return String.format("%.2f", rate * 100); //$NON-NLS-1$
    }

    private static long parseAmount(Text text)
    {
        if (text == null || text.isDisposed())
            return 0L;
        try
        {
            return Values.Amount.factorize(Double.parseDouble(text.getText().replace(",", ".").trim())); //$NON-NLS-1$ //$NON-NLS-2$
        }
        catch (NumberFormatException e)
        {
            return 0L;
        }
    }

    private static double parsePercent(Text text)
    {
        if (text == null || text.isDisposed())
            return 0.0;
        try
        {
            return Double.parseDouble(text.getText().replace(",", ".").trim()) / 100.0; //$NON-NLS-1$ //$NON-NLS-2$
        }
        catch (NumberFormatException e)
        {
            return 0.0;
        }
    }

    private static LocalDate parseDate(Text text)
    {
        if (text == null || text.isDisposed())
            return null;
        try
        {
            return LocalDate.parse(text.getText().trim());
        }
        catch (DateTimeParseException e)
        {
            return null;
        }
    }

    private static void safeSet(Text text, String value)
    {
        if (text != null && !text.isDisposed())
            text.setText(value != null ? value : ""); //$NON-NLS-1$
    }

    private static void safeGetName(Text text, ScenarioAsset asset)
    {
        if (text != null && !text.isDisposed())
            asset.setName(text.getText().trim());
    }

    private static String assetTypeLabel(AssetType type)
    {
        return switch (type)
        {
            case FINANCIAL -> Messages.ScenarioAssetTypeFinancial;
            case CASH -> Messages.ScenarioAssetTypeCash;
            case REAL_ESTATE -> Messages.ScenarioAssetTypeRealEstate;
            case PENSION -> Messages.ScenarioAssetTypePension;
        };
    }
}
