package name.abuchen.portfolio.ui.views.scenario;

import java.time.LocalDate;
import java.time.Month;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.jface.layout.TableColumnLayout;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnWeightData;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;

import name.abuchen.portfolio.model.ScenarioDefinition;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.snapshot.ScenarioProjectionResult;
import name.abuchen.portfolio.ui.Messages;

/* package */ class ScenarioTableTab
{
    /** One row = one December snapshot (or end-of-projection). */
    private record YearRow(int year, double[] assetValues, double total, double mcP50)
    {
    }

    private TableViewer viewer;

    public Control createControl(Composite parent)
    {
        Composite container = new Composite(parent, SWT.NONE);
        TableColumnLayout layout = new TableColumnLayout();
        container.setLayout(layout);

        viewer = new TableViewer(container, SWT.FULL_SELECTION | SWT.BORDER);
        viewer.getTable().setHeaderVisible(true);
        viewer.getTable().setLinesVisible(true);
        viewer.setContentProvider(ArrayContentProvider.getInstance());

        // Year column
        TableViewerColumn yearCol = new TableViewerColumn(viewer, SWT.RIGHT);
        yearCol.getColumn().setText(Messages.ColumnYear);
        yearCol.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return String.valueOf(((YearRow) element).year());
            }
        });
        layout.setColumnData(yearCol.getColumn(), new ColumnWeightData(10, 60));

        // Total (deterministic) column
        TableViewerColumn totalCol = new TableViewerColumn(viewer, SWT.RIGHT);
        totalCol.getColumn().setText(Messages.LabelScenarioDeterministic);
        totalCol.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return Values.Amount.format(Math.round(((YearRow) element).total()));
            }
        });
        layout.setColumnData(totalCol.getColumn(), new ColumnWeightData(20, 120));

        // MC P50 column (only shown when MC is available)
        TableViewerColumn mcCol = new TableViewerColumn(viewer, SWT.RIGHT);
        mcCol.getColumn().setText(Messages.LabelScenarioMCMedian);
        mcCol.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                double v = ((YearRow) element).mcP50();
                return v < 0 ? "-" : Values.Amount.format(Math.round(v)); //$NON-NLS-1$
            }
        });
        layout.setColumnData(mcCol.getColumn(), new ColumnWeightData(20, 120));

        return container;
    }

    public void setResult(ScenarioProjectionResult result, ScenarioDefinition scenario)
    {
        if (viewer == null)
            return;

        if (result == null)
        {
            viewer.setInput(null);
            return;
        }

        viewer.setInput(buildYearlyRows(result));
    }

    private List<YearRow> buildYearlyRows(ScenarioProjectionResult result)
    {
        LocalDate[] dates = result.getDates();
        double[] total = result.getDeterministicTotal();
        double[] p50 = result.getMonteCarloP50();
        double[][] det = result.getDeterministicValues();

        List<YearRow> rows = new ArrayList<>();

        for (int i = 0; i < dates.length; i++)
        {
            // Sample at December (or the last index)
            boolean isDecember = dates[i].getMonth() == Month.DECEMBER;
            boolean isLast = i == dates.length - 1;

            if (!isDecember && !isLast)
                continue;

            double[] assetValues = new double[det.length];
            for (int a = 0; a < det.length; a++)
                assetValues[a] = det[a][i];

            double mcValue = (p50 != null) ? p50[i] : -1.0;
            rows.add(new YearRow(dates[i].getYear(), assetValues, total[i], mcValue));
        }

        return rows;
    }
}
