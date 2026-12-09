Live orders, menu, inventory and active discounts are available to the backend. It uses Gemini for AI insights, promotion suggestions and open-ended advice, while using live data lookups for factual student questions about the queue or ingredients. If the Gemini API key is missing or sales data is insufficient, the backend automatically switches to local data-driven calculations so all AI features keep running smoothly.

```mermaid
flowchart TD
    DATA["Live data: orders, menu, stock, and active discounts"] --> BACKEND["SmartBite backend"]
    OWNER["Owner requests AI insights, promo ideas, or advice"] --> BACKEND
    STUDENT["Student asks about queue, ingredients, or meal advice"] --> BACKEND

    BACKEND --> TYPE{"Request type?"}
    TYPE -- "Supported student fact (Factual question): queue or ingredients" --> FACT["Look up current backend data"]
    FACT --> CHATUI["SmartBite chat"]

    TYPE -- "Meal or business advice" --> CHAT["Gemini creates a context-aware answer"]
    CHAT --> CHATUI

    TYPE -- "Sales insight or promotion idea" --> ANALYSIS["Gemini analyzes order and menu data"]
    ANALYSIS --> DASH["Staff dashboard shows AI insights and promotion suggestions"]
    DASH --> ACTIVATE{"Owner activates a promotion?"}
    ACTIVATE -- Yes --> DISCOUNT["Save active discount for checkout"]
```
