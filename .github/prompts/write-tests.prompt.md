---
mode: agent
description: Write tests for one flow
---
Write tests for the ${input:flow} flow using codebase.
For EACH endpoint, cover:
- Happy path (valid input, expected response and status code)
- Validation failures (missing/invalid/malformed fields)
- Authentication/authorization (no token, wrong role)
- Not found / conflict / duplicate cases
- Business-rule edge cases (boundaries, nulls, empty lists, limits)
- Dependency failure (service throws, DB error, third-party timeout) and assert correct error response
- Side effects (verify mocks were called with the right args, called the right number of times)

## Rules
- Unit tests for the service layer + controller/API tests for the routes.
- Mock all external I/O; tests must be isolated, deterministic, and independent of order.
- Use clear names: "should <expected behavior> when <condition>".
- Arrange-Act-Assert structure, with shared setup in beforeEach/fixtures.
- Don't change production code. If you find a bug or untestable code, list it at the end instead of fixing it.
- Don't invent behavior: base every assertion on what the code actually does.

## Finish
- Run the tests and fix failures caused by the tests themselves.
- Give a summary table: endpoint | scenarios covered | anything skipped and why.
- Report an estimated coverage gap for this flow.