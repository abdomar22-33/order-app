\# Automated Testing Pipeline Report



Student: 202310788



\## 1. First defect found, the test that exposed it, and the fix



The first defect I found was in `OrderService.checkout`: a quantity of zero was

accepted. The unit test `zeroQuantityIsRejectedBeforeGateway` failed with

"Expected IllegalArgumentException to be thrown, but nothing was thrown".

The validation was `quantity < 0`, so I changed it to `quantity <= 0`.



The second defect was in `applyDiscount`: the code used `subtotal >= 100`, so a

subtotal of exactly 100 got the 10% discount, while the README says the discount

applies only when the subtotal is greater than 100. The test

`subtotalOfExactlyOneHundredGetsNoDiscount` failed with "expected 100.0 but was

90.0". I changed the condition to `subtotal > 100`.



I committed the failing tests first (97a277c) and the fix afterwards (150c03b),

so the history shows the defects being exposed before they were fixed.



\## 2. Fastest and slowest level



Times from the green pipeline run (test step only, as printed by each tool):



\- Unit tests (Maven): Total time 4.158 s

\- API tests (Playwright): 7 passed in 631 ms

\- UI tests (Playwright): 2 passed in 987 ms



Whole job times in the same run: unit-tests about 14 s, api-tests 18 s,

ui-tests 36 s.



Counting only the test execution, API was the fastest (631 ms) and unit

(Maven, 4.158 s) the slowest, because Maven compiles the project and starts the

JUnit and Mockito engine. Counting whole jobs, the order is as expected: unit

is fastest and UI is slowest, since the UI job installs Chromium and its system

dependencies. The unit tests themselves ran in about 1 s locally.



\## 3. Why UI tests run last, and what if the order were reversed



UI tests are the most expensive level to set up: the job must install Chromium,

start the backend and drive a real browser. They also fail for the widest range

of reasons. Running them last means cheap checks fail first and the expensive

job never starts. I saw this in the deliberately broken run (#3): unit-tests

passed, api-tests failed after 23 s and ui-tests was skipped after 0 s.

If the order were reversed, a simple defect would only be reported after the

slowest job had finished, so feedback would be slower and more runner time

would be spent on a build that was already broken.



\## 4. What changed so the tests run on the pipeline and not only locally



\- The workflow installs Java 25 and Node 22 on a clean runner.

\- The backend is started in the background with `nohup mvn spring-boot:run`

&#x20; and the job polls `http://localhost:8080/` until it answers, so the tests do

&#x20; not start before the app is ready.

\- Playwright dependencies are installed with `npm ci` using the committed

&#x20; `e2e/package-lock.json`, and Chromium with `npx playwright install --with-deps chromium`.

\- Each job is independent because each runs on a fresh machine, so each one

&#x20; checks out the code and starts its own backend.

\- The Playwright HTML report is uploaded as an artifact when the UI job fails.

\- Locally I also had to stop an old process that was using port 8080 rather

&#x20; than changing the port, because the pipeline expects 8080.



\## 5. A failure for a reason I did not expect



After I restored the 404 response, run #5 failed in api-tests after 2m 16s.

The test code was not the cause. The log of the "Wait for backend" step

printed "Backend did not start", followed by the backend log. That log showed

many warnings "status code: 429, reason phrase: Too Many Requests" while Maven

tried to download metadata from Maven Central, and the last line before the

failure was Maven downloading `spring-boot-buildpack-platform`. So Maven could

not fetch the plugin dependencies for `spring-boot:run` in time, and my wait

loop (60 tries, 2 s apart) gave up. The code compiled fine and unit-tests was

green. I re-ran the failed jobs without changing any file and the run turned

green (api-tests 18 s, ui-tests 36 s). The cause was an external rate limit

on the dependency download, not a bug in the application or the tests.

