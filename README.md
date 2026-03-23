🤖 AI Multi-Tool (AI Cross-Validation Platform)
AI Multi-Tool is a web application designed to streamline the management of multiple Generative AI models such as Gemini, ChatGPT, DeepSeek, and Ollama. It allows users to register various AI via API inputs and perform simultaneous cross-validation by sending a single prompt to all registered models at once to compare their responses side-by-side.

✨ Key Features
Integrated Multi-API Management: Easily register and manage API keys for various AI providers, including Google Gemini, OpenAI (ChatGPT), DeepSeek, Anthropic, and local models like Ollama.

Real-time Cross-Validation: Enter a prompt in the "Write Prompt" page to receive simultaneous responses from all registered AI models, displayed in a horizontal layout for easy comparison.

Individual & Multi-Chat Support: Switch between a unified multi-chat view for comparison and independent chat modes for specific AI models to carry out focused conversations.

User-Specific Customization: Features a login system that allows each user to securely save and maintain their own unique set of API keys and model configurations.

Dynamic Responsive UI: Includes a collapsible sidebar that dynamically updates with registered AI models, optimizing screen space for a better user experience.

🛠 Tech Stack
Frontend
HTML5 / CSS3: Built with a modern dark-mode UI using Flexbox for a clean, organized layout.

Vanilla JavaScript: Handles all DOM manipulations, asynchronous API communications (Fetch API), and real-time UI rendering without external libraries.

Responsive Design: Implements a "hamburger" menu and horizontal scrolling for multi-chat containers to support various screen sizes.

Backend
Java Servlet (Jakarta EE): Utilizes specialized servlets (AuthServlet, ApiServlet, ChatServlet) to handle authentication, API management, and AI communication logic separately.

RESTful API Integration: Acts as an intermediary server to securely communicate with the endpoints of different AI service providers.

File-based Data Management: Manages user credentials and API configurations in JSON and text formats within server directories.

Libraries
Google Gson (2.10.1): Used for parsing and generating complex JSON data to ensure seamless data exchange between the frontend and backend.

🔍 Technical Highlights
1. Versatile API Routing (ChatServlet)
The server-side logic handles different API endpoints and request structures for each AI provider using a robust switch-case routing system. This abstracts the complexity of different API payloads (e.g., Gemini vs. OpenAI vs. Ollama) away from the user.

2. Asynchronous Parallel Requests (handleMultiAiSend)
Leveraging JavaScript’s Promise.all, the application sends requests to multiple AI models in parallel. This ensures that the response time of one model does not block others, providing an efficient cross-validation experience.

3. Dynamic Sidebar Integration
When a user registers a new AI model, the sidebar menu and multi-chat UI components are updated dynamically without requiring a page refresh, enhancing the application's interactivity.

🚀 Getting Started

💻 System Requirements & Environment
To ensure the program runs correctly, please verify your development and deployment environment:

Java (JDK): Developed using JDK 20.

Web Server (WAS): Requires Apache Tomcat 10.1 or higher.
- Note: This project utilizes the jakarta.* package. Versions of Tomcat 9 or lower are not compatible as they do not support this namespace.

API Registration: Go to the "AI Management" menu and register your personal API keys (Gemini, OpenAI, etc.).

Cross-Validation: Simply type your question in the prompt area and compare the intelligence of different models instantly!


Developers: Yong-won Seok(@Daelim University, Dept. of Computer Information)