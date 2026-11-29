# LaylaTrip optional FastAPI/LLM service

It connects to **the existing Spring Boot demo catalog using read-only function tools**. It is NOT a real booking supplier and cannot charge or book. The main Spring Boot app continues to run without this service using the deterministic `RULE_BASED_DEMO` planner.

## Windows quick start

Open a new PowerShell terminal in `ai-service/` after starting Java on port 8080:

```powershell
py -3 -m pip install -r requirements.txt
$env:OPENAI_API_KEY = 'your key, never commit'
py -3 -m uvicorn app:app --host 127.0.0.1 --port 8001
```

In a **second terminal** in the root of `LaylaTrip-AI-Upgrade`, stop the existing Java process and restart with:

```powershell
$env:AI_SERVICE_URL = 'http://127.0.0.1:8001'
powershell -ExecutionPolicy Bypass -File .\start-windows.ps1
```

Visit `http://localhost:8080`. The Spring Boot chat endpoint calls Python; Python calls the demo catalog tools and then the model. **OpenAI API billing and model access require a separate API account**. If no API key or the Python service is unavailable, Java responds using the clearly labeled deterministic fallback. You can choose a supported model via `OPENAI_MODEL`.

For deployment, use a random `AI_SERVICE_TOKEN` in both processes, bind Python only to an internal private interface, and secure all external AI routes with authentication and rate limits. Do not log sensitive traveler details or API keys. This is a dev starter, not an audited production service.
