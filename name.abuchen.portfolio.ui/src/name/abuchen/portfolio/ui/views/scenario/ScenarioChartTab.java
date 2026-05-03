package name.abuchen.portfolio.ui.views.scenario;

import java.time.LocalDate;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swtchart.ILineSeries;
import org.eclipse.swtchart.LineStyle;

import name.abuchen.portfolio.model.ScenarioDefinition;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.snapshot.ScenarioProjectionResult;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.util.Colors;
import name.abuchen.portfolio.ui.util.chart.TimelineChart;

/* package */ class ScenarioChartTab
{
    private static final Color[] ASSET_COLORS = {
                    Colors.EQUITY, Colors.CASH, Colors.ICON_ORANGE, Colors.ICON_GREEN,
                    Colors.DARK_RED, Colors.DARK_GREEN, Colors.BLUE, Colors.CPI
    };

    private TimelineChart chart;

    public Control createControl(Composite parent)
    {
        chart = new TimelineChart(parent);
        chart.getToolTip().setValueFormat(Values.Amount.format());
        return chart;
    }

    public void setResult(ScenarioProjectionResult result, ScenarioDefinition scenario)
    {
        chart.getSeriesSet().removeAllSeries();

        if (result == null || result.getDates().length == 0)
        {
            chart.redraw();
            return;
        }

        LocalDate[] dates = result.getDates();

        // Per-asset breakdown — thin colored lines
        double[][] detValues = result.getDeterministicValues();
        String[] names = result.getAssetNames();
        for (int a = 0; a < names.length; a++)
        {
            Color color = ASSET_COLORS[a % ASSET_COLORS.length];
            ILineSeries<Integer> series = chart.addDateSeries(
                            "det-asset-" + a, dates, //$NON-NLS-1$
                            toMajorUnits(detValues[a]),
                            color, names[a]);
            series.setLineWidth(1);
        }

        // Deterministic total — solid dark line, thicker
        ILineSeries<Integer> totalSeries = chart.addDateSeries(
                        "det-total", dates, //$NON-NLS-1$
                        toMajorUnits(result.getDeterministicTotal()),
                        Colors.TOTALS,
                        Messages.LabelScenarioDeterministic);
        totalSeries.setLineWidth(3);

        // Monte Carlo bands
        if (result.hasMonteCarloData())
        {
            ILineSeries<Integer> p50 = chart.addDateSeries(
                            "mc-p50", dates, //$NON-NLS-1$
                            toMajorUnits(result.getMonteCarloP50()),
                            Colors.DARK_GRAY,
                            Messages.LabelScenarioMCMedian);
            p50.setLineStyle(LineStyle.DASH);
            p50.setLineWidth(2);

            ILineSeries<Integer> p10 = chart.addDateSeries(
                            "mc-p10", dates, //$NON-NLS-1$
                            toMajorUnits(result.getMonteCarloP10()),
                            Colors.GRAY,
                            Messages.LabelScenarioMCP10);
            p10.setLineStyle(LineStyle.DOT);
            p10.setLineWidth(1);

            ILineSeries<Integer> p90 = chart.addDateSeries(
                            "mc-p90", dates, //$NON-NLS-1$
                            toMajorUnits(result.getMonteCarloP90()),
                            Colors.GRAY,
                            Messages.LabelScenarioMCP90);
            p90.setLineStyle(LineStyle.DOT);
            p90.setLineWidth(1);
        }

        chart.adjustRange();
    }

    /** Converts minor-unit double[] (cents) to major-unit double[] (euros) for display. */
    private static double[] toMajorUnits(double[] values)
    {
        double divider = Values.Amount.divider();
        double[] result = new double[values.length];
        for (int i = 0; i < values.length; i++)
            result[i] = values[i] / divider;
        return result;
    }

    public TimelineChart getChart()
    {
        return chart;
    }
}
