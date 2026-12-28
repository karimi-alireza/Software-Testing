package todo;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.openqa.selenium.support.ui.ExpectedConditions.numberOfElementsToBeLessThan;
import static org.openqa.selenium.support.ui.ExpectedConditions.visibilityOfElementLocated;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class TaskUiTest {

    @LocalServerPort
    private int port;
    private WebDriver driver;
    private WebDriverWait wait;

    @BeforeEach
    void setUp() {
        ChromeOptions options = new ChromeOptions();
        if (Boolean.getBoolean("headless")) {
            options.addArguments("--headless=new");
        }
        driver = new ChromeDriver(options);
        wait = new WebDriverWait(driver, Duration.ofSeconds(5));
        driver.get("http://localhost:" + port + "/");
    }

    @AfterEach
    void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }

    @Test
    void addingTaskShowsItsTitleAndPersistsAfterRefresh() {
        String title = "خرید کتاب";

        addTask(title);

        assertEquals(List.of(title), visibleTitles(), "Adding a task should show it exactly once");
        assertEquals("", driver.findElement(By.id("task-title")).getDomProperty("value"),
                "The title field should clear after a successful submission");

        driver.navigate().refresh();
        waitForRow(title);
        assertEquals(List.of(title), visibleTitles(), "The saved task should survive a reload");
    }

    @Test
    void deletingTaskRemovesOnlyTheSelectedTask() {
        String first = "مطالعه درس";
        String middle = "پرداخت قبض";
        String last = "خرید میوه";
        addTask(first);
        WebElement target = addTask(middle);
        addTask(last);
        assertEquals(List.of(first, middle, last), visibleTitles(), "The target must be between two tasks");

        target.findElement(By.className("delete-task")).click();

        // Wait for a removal, then let the assertion identify which row disappeared.
        wait.until(numberOfElementsToBeLessThan(By.cssSelector("#task-list li"), 3));
        assertEquals(List.of(first, last), visibleTitles(), "Delete should remove only the clicked row");

        driver.navigate().refresh();
        // The list starts empty while GET /tasks is pending.
        waitForRow(last);
        assertEquals(List.of(first, last), visibleTitles(), "The deleted task should stay gone after reload");
    }

    private WebElement addTask(String title) {
        driver.findElement(By.id("task-title")).sendKeys(title);
        driver.findElement(By.id("add-task")).click();
        return waitForRow(title);
    }

    private WebElement waitForRow(String title) {
        By row = By.xpath("//ul[@id='task-list']/li[span[@class='task-title' and text()='" + title + "']]");
        return wait.until(visibilityOfElementLocated(row));
    }

    private List<String> visibleTitles() {
        return driver.findElements(By.cssSelector("#task-list .task-title")).stream()
                .map(WebElement::getText)
                .toList();
    }
}
