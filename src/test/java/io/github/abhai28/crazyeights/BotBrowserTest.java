package io.github.abhai28.crazyeights;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.openqa.selenium.By;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

@EnabledIfSystemProperty(named = "browserTests", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BotBrowserTest {
    @LocalServerPort int port;

    @Test
    void soloSetupAndResumeOnMobile() {
        var driver = new ChromeDriver(new ChromeOptions().addArguments("--headless=new"));
        try {
            var wait = new WebDriverWait(driver, Duration.ofSeconds(10));
            driver.executeCdpCommand("Emulation.setDeviceMetricsOverride",
                    Map.of("width", 360, "height", 800, "mobile", true, "deviceScaleFactor", 1));
            driver.get("http://localhost:" + port);
            wait.until(ExpectedConditions.elementToBeClickable(By.id("newGame"))).click();
            new Select(driver.findElement(By.id("players"))).selectByValue("6");
            assertEquals("5", new Select(driver.findElement(By.id("bots"))).getFirstSelectedOption().getDomProperty("value"));
            driver.findElement(By.xpath("//button[normalize-space(.)='Hard']")).click();
            assertEquals(true, driver.executeScript("return document.documentElement.scrollWidth <= innerWidth"));
            wait.until(ExpectedConditions.elementToBeClickable(By.id("joinRoom"))).click();
            wait.until(ExpectedConditions.elementToBeClickable(By.id("startBtn"))).click();
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".card")));
            driver.navigate().refresh();
            wait.until(ExpectedConditions.textToBe(By.id("p6"), "Bot 5: 0"));
            assertEquals("5 bots · hard", driver.findElement(By.className("botLevel")).getText().toLowerCase(java.util.Locale.ROOT));
            assertEquals(5, driver.findElements(By.cssSelector(".card")).size());
            assertEquals(true, driver.executeScript("return document.documentElement.scrollWidth <= innerWidth"));
        } finally {
            driver.quit();
        }
    }
}
