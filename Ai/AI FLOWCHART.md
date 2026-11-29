```mermaid
flowchart TD
    %% Define Styles
    classDef main fill:#f9f9f9,stroke:#333,stroke-width:2px;
    classDef highlight fill:#ffeaa7,stroke:#fdcb6e,stroke-width:2px;
    classDef accent fill:#dfe6e9,stroke:#b2bec3,stroke-width:2px;
    
    %% [1] Data Collection & Testing
    subgraph S1 ["[1] DATA COLLECTION & TESTING"]
        A["Student Orders"] --> B["Java Backend <br/>(Store Data to Database)"]
        
        C["Testing Phase:<br/>Prepare Sales Dataset"] -.-> D["Google AI Studio <br/>(Test & Tune Prompt) "]
    end

    %% [2] AI Core Analysis & Recommendations
    subgraph S2 ["[2] AI CORE ANALYSIS & RECOMMENDATIONS"]
        E["Owner Clicks:<br/>Generate AI Recommendation "] --> F["Java Backend <br/>(Provide Sales Data API)"]
        F --> G["AI API Model <br/>(Analyze via Prompt)"]
        
        subgraph S2_A ["AI Core Processing"]
            G --> H1["Best-selling / Lowest-selling"]
            G --> H2["Peak Hour Analysis<br/>(Sales Analysis)"]
            G --> H3["AI Promotion Recommendation<br/>(e.g., Fried Noodles 10% discount)"]
        end
        
        subgraph S2_B ["Task 4 (Extra Feature): Food Recommendation by Budget & Preference (Optional) "]
            I1["Student Input:<br/>Budget RM10, Preference: Rice"] --> I2["AI Budget Recommendation Model"]
            I2 --> I3["Return Recommended List<br/>(Chicken Rice, Nasi Lemak...)"]
        end
    end

    %% [3] Integration & Frontend Display
    subgraph S3 ["[3] INTEGRATION & FRONTEND DISPLAY"]
        J["AI API Returns Results <br/>(Return AI Results)"] --> K["Java Backend <br/>(Format & Forward Results)"]
        K --> L["Frontpage Dashboard <br/>(Frontend - Person 1)"]
        
        subgraph L_Items ["Dashboard Content"]
            L1["• Best-selling Food"]
            L2["• Lowest-selling Food"]
            L3["• Sales Analysis"]
            L4["• Promotion Recommendation"]
        end
        L --> L_Items
    end

    %% Process Connections
    B --> E
    D -.->|test routes| J
    H1 --> J
    H2 --> J
    H3 --> J
    I3 -.-> J
```