# Exercise 6: To-Do List Application

This project is a local application built with Java 17 and Spring Boot 3. Both the Persian user interface and the API are served from the same server, and data is stored only in memory—so shutting down the server will clear the list.

[راهنمای فارسی اجرای تست‌ها و توضیح سناریوها](TESTING.fa.md)

## Prerequisites

- JDK 17 is installed, and `java -version` and `javac -version` report version 17.
- Google Chrome is installed.
- For API tests, use Postman or Newman (with Node.js).
- An internet connection is required for the first run so Maven and the project dependencies can be downloaded. Selenium Manager may also need internet access on the first test run to download ChromeDriver.

Maven does not need to be installed separately; the Maven Wrapper files are included in the repository.

## Running the Application

For manual use and API testing, start the server in the project root and leave it running. The Selenium tests start their own server.

| Operating System | Command |
| --- | --- |
| Linux and macOS | `./mvnw spring-boot:run` |
| Windows (PowerShell) | `.\mvnw.cmd spring-boot:run` |

Once the application is up, open the page at:

`http://localhost:8080`

## API Endpoints

### Get Page

- Method: `GET`
- URL: `http://localhost:8080/`
- Response: The to-do list page with status `200`.

### Get All Tasks

- Method: `GET`
- URL: `http://localhost:8080/tasks`
- Response: Status `200` and a JSON array. An empty array (`[]`) is returned at startup.

### Add Task

- Method: `POST`
- URL: `http://localhost:8080/tasks`
- In Postman, select `raw` for the body type and `JSON` for the format.

Example valid body:

```json
{
  "title": "خرید کتاب"
}
```

A successful response returns status `201` and the created task object containing `id` and `title`. Leading and trailing whitespace in the title is trimmed. Duplicate titles are allowed.

Example invalid body for testing error responses:

```json
{
  "title": "   "
}
```

An empty title, a whitespace-only title, a missing title, or a non-string value is rejected with status `400` and the following response, without modifying the list:

```json
{
  "error": "Title is required"
}
```

### Delete Task

- Method: `DELETE`
- Example URL: `http://localhost:8080/tasks/1`
- On successful deletion, the response is `204` with no body.
- If the numeric ID does not exist in the list, the response is `404` as follows:

```json
{
  "error": "Task not found"
}
```

IDs start at 1 and increment sequentially; deleting a task does not reuse its ID.

## API tests with Postman

Import [Todo](Postman/Todo.postman_collection.json) and select **Run collection**.
The three requests use `{{baseUrl}}/tasks` (default `http://localhost:8080/tasks`).
Their post-response scripts are also saved as individual files.

| Request | Expected result | Script |
| --- | --- | --- |
| POST with a padded title | 201, positive integer ID and trimmed title | [Create](Postman/create-task.js) |
| GET the list | 200, valid tasks with distinct IDs, including the newly created task | [List](Postman/list-tasks.js) |
| POST with `{}` | 400 and the exact missing-title error | [Reject](Postman/create-without-title.js) |

Alternatively, with Node.js installed, run the collection from a second terminal:

```sh
npx --yes newman@6 run Postman/Todo.postman_collection.json
```

A complete run executes seven checks. Each run adds one task to the in-memory list.
The list check uses the ID returned in that run, so existing tasks with the same title are fine.
Restart the application to clear the list.

## Browser tests with Selenium and JUnit 5

[TaskUiTest](src/test/java/todo/TaskUiTest.java) launches the real application on a free port
with a fresh in-memory list for each test. Chrome opens and closes automatically.
The first test adds a task. The second creates three tasks and deletes the middle one,
so a button that always removes the first or last row will fail the test.
Both check the displayed list before and after a page refresh.

| Operating system | Visible Chrome | Headless Chrome |
| --- | --- | --- |
| Linux and macOS | `./mvnw test` | `./mvnw test -Dheadless=true` |
| Windows (PowerShell) | `.\mvnw.cmd test` | `.\mvnw.cmd test "-Dheadless=true"` |

Maven writes the test results to `target/surefire-reports/`.
