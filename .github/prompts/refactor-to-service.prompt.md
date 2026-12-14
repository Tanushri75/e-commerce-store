---
mode: agent
description: Refactor one controller to use a service layer
---
Refactor the ${input:flow:Flow name} controller so it uses a service layer.

Target structure: Controller -> Service -> Repository
- Controller: HTTP concerns only (parsing, status codes, responses).
- Service: all business logic, mapping, and transactions.
- Repository: data access only.

## Reference examples
Existing services to copy conventions from:
- #file:CartService
- #file:UserService

## Steps
1. **Learn conventions.** Study the reference services above (and their controllers/tests) using #codebase. Follow their structure, naming, DI style, DTO/mapper usage, exception handling, logging, and comment style exactly.
2. **Locate and analyze.** Find the ${input:flow} controller.
3. **Refactor.** Create the service (plus interface if the references use one). Move all logic out of the controller, which must no longer touch the repository.
4. **Verify.** Update or add tests (controller mocks service, service mocks repository), build, and run them.
5. **Summarize.** Give a table of file | change, plus any behavior risks.

## Rules
- Preserve behavior exactly: same routes, contracts, status codes, and error messages.
- Touch only the ${input:flow} flow. No unrelated renames or cleanups.
- Don't invent behavior. Ask if unclear.