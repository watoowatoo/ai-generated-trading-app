package com.tradingcockpit;

import com.tradingcockpit.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Beginner focused day-trading education, monitoring, analysis and paper-trading application.
 *
 * <p>The application never routes orders to a real broker: every execution is simulated.</p>
 */
@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class TradingCockpitApplication {

    public static void main(String[] args) {
        SpringApplication.run(TradingCockpitApplication.class, args);
    }
}
