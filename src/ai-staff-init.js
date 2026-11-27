import { mountStaffAssistant } from './ai-assistant.js';

const staffAIContainer = document.getElementById('staff-ai-chat');

if (staffAIContainer) {
  mountStaffAssistant(staffAIContainer);
}