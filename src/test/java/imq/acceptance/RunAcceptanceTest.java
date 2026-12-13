package imq.acceptance;

import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

/**
 * Runs the Cucumber acceptance scenarios in src/test/resources/features.
 * Each scenario is tagged with the requirement it accepts (@REQ-01..@REQ-10).
 * Run one requirement: ./mvnw test -Dtest=RunAcceptanceTest -Dcucumber.filter.tags=@REQ-05
 */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features")
public class RunAcceptanceTest {
}
