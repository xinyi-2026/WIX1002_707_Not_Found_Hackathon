# SmartBite - Campus Food Ordering System

## How to Run

### 1. AI Configuration 
1. Go to `Backend/SmartBite/`.
2. Copy `config.example.txt` and rename the copy to `config.txt`.
3. Replace `YOUR_API_KEY_HERE` with your own Gemini API key.

### 2. Start the Backend
1. Open `Backend/SmartBite` in NetBeans or VS Code.
2. Run `src/model/Main.java`.
3. Wait until the console displays `SMARTBITE BACKEND READY` (running on `http://localhost:8080`).

### 3. Open the Frontend
1. Open the project folder in VS Code.
2. Open the terminal.
3. Navigate to the Frontend folder: cd Frontend
4. Install the required dependencies: npm install
5. Start the Vite development server: npm.cmd run dev
6. Open the frontend URL displayed in the terminal. By default: http://localhost:5174/

### 4. Deploying the AI Integration
- Set `GEMINI_API_KEY` as a secret environment variable on the host running the Java backend.
- Set `VITE_API_BASE_URL` on the frontend host to the public Java API base URL, ending in `/api`.
- Keep the Gemini key on the backend. Do not use a `VITE_GEMINI_API_KEY` variable or put the key in frontend code.
- The local `Backend/SmartBite/config.txt` file is ignored by Git, so it is not available to a backend deployed from the repository. Use the backend host's environment-variable settings instead.
