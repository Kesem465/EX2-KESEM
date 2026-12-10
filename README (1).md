# Project Registration Acceptance Tests

Four JUnit 5 acceptance tests cover successful registration, retry after a missing partner ID, unavailable registration storage, and retry after correcting an invalid proposal email.

The tests call the `ProjectSystem` interface through an in-memory stub. The results verify the test runner and its connection to the stub. A bridge to the real application is needed to verify production behavior.

## Requirements

- JDK 11 or later

## Run the tests

Open a terminal in the repository folder containing `ProjectRegistrationAcceptanceTest.java` and the included JUnit JAR. Run these commands in order:

```bash
javac -cp junit-platform-console-standalone-1.11.4.jar ProjectRegistrationAcceptanceTest.java
java -jar junit-platform-console-standalone-1.11.4.jar execute --class-path . --select-class ProjectRegistrationAcceptanceTest
```

Expected result: **4 tests successful, 0 tests failed**.
