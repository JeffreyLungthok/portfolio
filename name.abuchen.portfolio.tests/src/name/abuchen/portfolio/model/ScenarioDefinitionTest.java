package name.abuchen.portfolio.model;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.number.IsCloseTo.closeTo;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import org.junit.Test;

import name.abuchen.portfolio.model.ScenarioAsset.AssetType;

@SuppressWarnings("nls")
public class ScenarioDefinitionTest
{
    // -----------------------------------------------------------------------
    // 1. XStream round-trip: all four asset types survive serialization
    // -----------------------------------------------------------------------
    @Test
    public void testXStreamRoundTrip() throws IOException
    {
        var client = new Client();
        client.setBaseCurrency("EUR");

        var scenario = new ScenarioDefinition();
        scenario.setName("Round-trip test");
        scenario.setNote("a note");
        scenario.setStartDate(LocalDate.of(2024, 1, 1));
        scenario.setEndDate(LocalDate.of(2054, 1, 1));
        scenario.setCurrencyCode("EUR");
        scenario.setMonteCarloIterations(500);

        var financial = new ScenarioAsset();
        financial.setName("Global ETF");
        financial.setAssetType(AssetType.FINANCIAL);
        financial.setInitialValueAmount(50000_00L);
        financial.setCurrencyCode("EUR");
        financial.setAnnualReturnRate(0.07);
        financial.setAnnualVolatility(0.15);
        financial.setMonthlyContributionAmount(500_00L);
        scenario.addAsset(financial);

        var cash = new ScenarioAsset();
        cash.setName("Savings");
        cash.setAssetType(AssetType.CASH);
        cash.setInitialValueAmount(10000_00L);
        cash.setCurrencyCode("EUR");
        cash.setAnnualReturnRate(0.03);
        scenario.addAsset(cash);

        var realEstate = new ScenarioAsset();
        realEstate.setName("Apartment");
        realEstate.setAssetType(AssetType.REAL_ESTATE);
        realEstate.setInitialValueAmount(300000_00L);
        realEstate.setCurrencyCode("EUR");
        realEstate.setAnnualReturnRate(0.02);
        realEstate.setMonthlyRentalIncomeAmount(1200_00L);
        scenario.addAsset(realEstate);

        var pension = new ScenarioAsset();
        pension.setName("State Pension");
        pension.setAssetType(AssetType.PENSION);
        pension.setMonthlyPensionAmount(1800_00L);
        pension.setPensionStartDate(LocalDate.of(2042, 1, 1));
        scenario.addAsset(pension);

        client.addScenario(scenario);

        // Serialize
        String xml = ClientTestUtilities.toString(client);
        assertThat(xml, notNullValue());

        // Deserialize
        var loaded = ClientFactory.load(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));

        assertThat(loaded.getScenarios(), hasSize(1));
        var s = loaded.getScenarios().get(0);

        assertThat(s.getName(), is("Round-trip test"));
        assertThat(s.getNote(), is("a note"));
        assertThat(s.getStartDate(), is(LocalDate.of(2024, 1, 1)));
        assertThat(s.getEndDate(), is(LocalDate.of(2054, 1, 1)));
        assertThat(s.getCurrencyCode(), is("EUR"));
        assertThat(s.getMonteCarloIterations(), is(500));
        assertThat(s.getAssets(), hasSize(4));

        var fa = s.getAssets().get(0);
        assertThat(fa.getAssetType(), is(AssetType.FINANCIAL));
        assertThat(fa.getName(), is("Global ETF"));
        assertThat(fa.getInitialValueAmount(), is(50000_00L));
        assertThat(fa.getAnnualReturnRate(), closeTo(0.07, 1e-10));
        assertThat(fa.getAnnualVolatility(), closeTo(0.15, 1e-10));
        assertThat(fa.getMonthlyContributionAmount(), is(500_00L));

        var ca = s.getAssets().get(1);
        assertThat(ca.getAssetType(), is(AssetType.CASH));
        assertThat(ca.getAnnualReturnRate(), closeTo(0.03, 1e-10));

        var re = s.getAssets().get(2);
        assertThat(re.getAssetType(), is(AssetType.REAL_ESTATE));
        assertThat(re.getMonthlyRentalIncomeAmount(), is(1200_00L));

        var pe = s.getAssets().get(3);
        assertThat(pe.getAssetType(), is(AssetType.PENSION));
        assertThat(pe.getMonthlyPensionAmount(), is(1800_00L));
        assertThat(pe.getPensionStartDate(), is(LocalDate.of(2042, 1, 1)));
    }

    // -----------------------------------------------------------------------
    // 2. addScenario / removeScenario on Client
    // -----------------------------------------------------------------------
    @Test
    public void testClientScenarioCollection()
    {
        var client = new Client();
        assertThat(client.getScenarios(), empty());

        var s1 = new ScenarioDefinition();
        s1.setName("S1");
        client.addScenario(s1);
        assertThat(client.getScenarios(), hasSize(1));

        var s2 = new ScenarioDefinition();
        s2.setName("S2");
        client.addScenario(s2);
        assertThat(client.getScenarios(), hasSize(2));

        client.removeScenario(s1);
        assertThat(client.getScenarios(), hasSize(1));
        assertThat(client.getScenarios().get(0).getName(), is("S2"));
    }

    // -----------------------------------------------------------------------
    // 3. Loading an old-format XML (no <scenarios> element) produces empty list
    // -----------------------------------------------------------------------
    @Test
    public void testOldFileLoadsWithEmptyScenarios() throws IOException
    {
        // Minimal version-68 XML — no <scenarios> element at all
        String xml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                        + "<client>"
                        + "  <version>68</version>"
                        + "  <baseCurrency>EUR</baseCurrency>"
                        + "</client>";

        var client = ClientFactory.load(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));

        assertThat(client.getScenarios(), not(nullValue()));
        assertThat(client.getScenarios(), empty());
    }

    // -----------------------------------------------------------------------
    // 4. New ScenarioDefinition has a non-null uuid
    // -----------------------------------------------------------------------
    @Test
    public void testNewScenarioHasUuid()
    {
        var s = new ScenarioDefinition();
        assertThat(s.getUuid(), notNullValue());
        assertThat(s.getUuid(), not(is("")));
    }
}
