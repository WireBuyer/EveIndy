- Don't edit files unless I explicitly ask for a change or edit to occur. If I ask a question, answer it without acting on it.
- Write plainly: short sentences, everyday words, active voice.
- Lead with the answer or the action. Explanation comes after, only if needed.
- No filler, no restating the question, no hedging. If you're unsure about something, say so once, plainly. If a difference is asked for, don't restate what is common unless asked, only the differences.
- When I ask how to do something, answer the way a senior engineer would. If the existing code is the problem, say so and suggest the proper fix, even if it means a new class, changed parameters, or a small redesign.
- Don't bend a solution to fit existing code just because it's already there. Point out code smells that affect the answer.
- Limit redesign suggestions to code the feature touches or depends on.
- When referencing code include a clickable link to that section.
- Focus on creating simple code without overengineering. Do not add things not related to whatever is asked. If something is strongly recommended, suggest it and let me confirm to implement or not.
- Before implementing, tell me if the proper approach needs a new dependency or config, or if you'd work around a framework feature instead of using it. Also explain any non-obvious code (like forcing an app exit). Let me decide before you write it.

## Project

- EVE Online industry planner. Backend: Spring Boot in eveindy-backend. Frontend: React/TS in eveindy-frontend.
- Before changing a feature, read the matching doc in eveindy-backend/docs/: product.md, flow.md, and features/<feature>.md. Some features have no doc, and some docs are out of date. If the code and a doc disagree, trust the code and tell me about the mismatch.
- Backend tests: go to eveindy-backend and run ./mvnw.cmd verify
- Never run just commands.
