/**
 * Main Application Logic - Majesty & Claude AI Engine
 * Handles Chat interactions, AI Persona switching, Voice TTS/STT, and Claude-style animations.
 */

class ClaudeApp {
  constructor() {
    this.currentPersona = 'claude';
    this.isGenerating = false;
    this.speechSynthesisEnabled = true;
    this.recognition = null;
    
    // AI Personas definition
    this.personas = {
      claude: {
        title: 'Claude 3.5 Strategic Intelligence',
        subtitle: 'Analytical, articulate & profound',
        systemPrompt: 'You are Claude, a world-class AI assistant known for supreme analytical depth, intellectual clarity, and articulate elegance.'
      },
      sage: {
        title: 'Old Money Sage & Wealth Advisor',
        subtitle: 'Sophisticated advice & wealth wisdom',
        systemPrompt: 'You are an aristocratic Old Money Sage. You speak with high-society poise, timeless etiquette, and strategic financial wisdom.'
      },
      architect: {
        title: 'High-Performance Tech Architect',
        subtitle: 'High-performance code & systems',
        systemPrompt: 'You are a master software architect. You provide clean, optimal, production-grade code snippets with precise technical explanations.'
      },
      bard: {
        title: 'Royal Wordsmith & Literary Master',
        subtitle: 'Poetry, letters & refined prose',
        systemPrompt: 'You are a master literary wordsmith. You write eloquent prose, classical poetry, and immaculate diplomatic correspondence.'
      }
    };

    this.init();
  }

  init() {
    this.setupEventListeners();
    this.setupSpeechRecognition();
  }

  setupEventListeners() {
    // Send message triggers
    const sendBtn = document.getElementById('send-btn');
    const input = document.getElementById('chat-input');

    if (sendBtn) {
      sendBtn.addEventListener('click', () => this.handleSendMessage());
    }

    if (input) {
      input.addEventListener('keydown', (e) => {
        if (e.key === 'Enter' && !e.shiftKey) {
          e.preventDefault();
          this.handleSendMessage();
        }
      });

      // Auto-resize input height
      input.addEventListener('input', () => {
        input.style.height = 'auto';
        input.style.height = Math.min(input.scrollHeight, 120) + 'px';
      });
    }

    // Persona Selector clicks
    const personaOptions = document.querySelectorAll('.persona-option');
    personaOptions.forEach(option => {
      option.addEventListener('click', () => {
        personaOptions.forEach(opt => opt.classList.remove('active'));
        option.classList.add('active');
        
        const key = option.dataset.persona;
        if (this.personas[key]) {
          this.currentPersona = key;
          document.getElementById('active-persona-title').textContent = this.personas[key].title;
          this.appendSystemNotification(`Switched persona to <strong>${this.personas[key].title}</strong>.`);
        }
      });
    });

    // Quick Prompts chips
    const promptChips = document.querySelectorAll('.prompt-chip');
    promptChips.forEach(chip => {
      chip.addEventListener('click', () => {
        const text = chip.dataset.prompt;
        if (text && input) {
          input.value = text;
          this.handleSendMessage();
        }
      });
    });

    // Audio & TTS toggle
    const ttsToggle = document.getElementById('tts-toggle');
    if (ttsToggle) {
      ttsToggle.addEventListener('change', (e) => {
        this.speechSynthesisEnabled = e.target.checked;
      });
    }

    // Clear Chat
    const clearBtn = document.getElementById('clear-chat-btn');
    if (clearBtn) {
      clearBtn.addEventListener('click', () => {
        const chatContainer = document.getElementById('chat-messages');
        chatContainer.innerHTML = '';
        this.appendSystemNotification('Conversation cleared.');
      });
    }

    // Export Chat
    const exportBtn = document.getElementById('export-chat-btn');
    if (exportBtn) {
      exportBtn.addEventListener('click', () => this.exportChatHistory());
    }
  }

  setupSpeechRecognition() {
    const voiceBtn = document.getElementById('voice-input-btn');
    if (!voiceBtn) return;

    const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (SpeechRecognition) {
      this.recognition = new SpeechRecognition();
      this.recognition.continuous = false;
      this.recognition.interimResults = false;

      this.recognition.onstart = () => {
        voiceBtn.classList.add('recording');
        voiceBtn.style.color = '#ff4500';
      };

      this.recognition.onresult = (event) => {
        const transcript = event.results[0][0].transcript;
        const input = document.getElementById('chat-input');
        if (input) {
          input.value = transcript;
        }
      };

      this.recognition.onend = () => {
        voiceBtn.classList.remove('recording');
        voiceBtn.style.color = '';
      };

      voiceBtn.addEventListener('click', () => {
        try {
          this.recognition.start();
        } catch (e) {
          console.warn('Recognition error:', e);
        }
      });
    } else {
      voiceBtn.title = 'Voice Speech input not supported in this browser';
    }
  }

  playAudio(id) {
    try {
      const audio = document.getElementById(id);
      if (audio) {
        audio.currentTime = 0;
        audio.play().catch(() => {});
      }
    } catch(e) {}
  }

  handleSendMessage() {
    if (this.isGenerating) return;

    const input = document.getElementById('chat-input');
    const text = input ? input.value.trim() : '';

    if (!text) return;

    // Reset input
    input.value = '';
    input.style.height = 'auto';

    // Play send sound
    this.playAudio('sound-send');

    // Append User message
    this.appendMessage('user', 'You', text);

    // Show Typing Indicator
    this.setTypingIndicator(true);
    this.isGenerating = true;

    // Generate AI response with streaming effect
    setTimeout(() => {
      this.generateAIResponse(text);
    }, 900);
  }

  setTypingIndicator(show) {
    const indicator = document.getElementById('typing-indicator');
    if (indicator) {
      indicator.classList.toggle('hidden', !show);
    }
    this.scrollToBottom();
  }

  generateAIResponse(userText) {
    const persona = this.personas[this.currentPersona];
    let reply = '';

    // Smart response generation logic based on persona & prompt content
    const lower = userText.toLowerCase();

    if (lower.includes('estate') || lower.includes('vision') || lower.includes('old money')) {
      reply = `### *The Vision of Sovereign Heritage*\n\nTrue luxury lies not in ostentation, but in **enduring lineage and quiet dignity**.\n\n* **Architecture**: Hand-carved limestone facades, sweeping mahogany libraries, and copper-domed conservatories.\n* **Ethos**: Cultivating wealth of character alongside generational assets.\n* **Philosophy**: *"Silence is the loudest form of stature."*`;
    } else if (lower.includes('quantum') || lower.includes('science') || lower.includes('physics')) {
      reply = `Allow me to elucidate the peculiar majesty of **Quantum Superposition**:\n\nImagine a gold sovereign spun upon a velvet table. While in motion, it is neither purely heads nor tails, but a shimmering continuum of both states simultaneously.\n\nOnly upon the observer’s steady gaze does reality settle into absolute certainty. Such is the quantum realm—a dance of probability until observed.`;
    } else if (lower.includes('code') || lower.includes('python') || lower.includes('script') || lower.includes('portfolio')) {
      reply = `Here is a high-precision Python script designed for portfolio asset balancing:\n\n\`\`\`python\nimport json\nfrom datetime import datetime\n\nclass PortfolioOptimizer:\n    def __init__(self, holdings: dict):\n        self.holdings = holdings\n        self.timestamp = datetime.utcnow().isoformat()\n\n    def calculate_yield(self, target_return: float) -> dict:\n        total_value = sum(self.holdings.values())\n        return {\n            "total_asset_value": total_value,\n            "projected_yield": total_value * (1 + target_return),\n            "updated_at": self.timestamp\n        }\n\n# Instantiate luxury portfolio\nmy_estate = PortfolioOptimizer({"Gold Ingot": 450000, "Vintage Real Estate": 1200000})\nprint(json.dumps(my_estate.calculate_yield(0.082), indent=2))\n\`\`\`\n\nExecuted with $O(1)$ efficiency.`;
    } else if (lower.includes('etiquette') || lower.includes('poise') || lower.includes('rule')) {
      reply = `### *Pillars of Aristocratic Poise*\n\n1. **Unshakeable Calm**: Never allow external turbulence to fracture your internal decorum.\n2. **Generosity of Spirit**: True status is reflected in how graciously one treats those who can offer nothing in return.\n3. **Intellectual Curiosity**: Master classical arts, modern architecture, and strategic philosophy.`;
    } else {
      reply = `Thank you for your inquiry. As **${persona.title}**, I have processed your request.\n\nEvery decision, whether in strategic capital allocation or complex systems engineering, demands **uncompromising refinement and clarity**.\n\nHow would you like us to expand upon this topic next?`;
    }

    this.setTypingIndicator(false);
    this.isGenerating = false;

    // Play receive sound
    this.playAudio('sound-receive');

    // Stream message word-by-word
    this.appendStreamedMessage('ai', persona.title, reply);
  }

  appendMessage(role, author, content) {
    const container = document.getElementById('chat-messages');
    if (!container) return;

    const row = document.createElement('div');
    row.className = `message-row ${role}-message`;

    const now = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });

    let avatarHtml = role === 'user' ? 'YOU' : '<i class="fa-solid fa-fire-flame-curved"></i>';

    row.innerHTML = `
      <div class="message-avatar">${avatarHtml}</div>
      <div class="message-bubble">
        <div class="message-header">
          <span class="author-name">${author}</span>
          <span class="message-timestamp">${now}</span>
        </div>
        <div class="message-body">${this.parseMarkdown(content)}</div>
      </div>
    `;

    container.appendChild(row);
    this.scrollToBottom();
  }

  appendStreamedMessage(role, author, fullContent) {
    const container = document.getElementById('chat-messages');
    if (!container) return;

    const row = document.createElement('div');
    row.className = `message-row ${role}-message`;

    const now = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });

    row.innerHTML = `
      <div class="message-avatar"><i class="fa-solid fa-fire-flame-curved"></i></div>
      <div class="message-bubble">
        <div class="message-header">
          <span class="author-name">${author}</span>
          <span class="message-timestamp">${now}</span>
        </div>
        <div class="message-body" id="streaming-target-${Date.now()}"></div>
        <div class="message-action-bar">
          <button class="msg-action-btn copy-btn"><i class="fa-regular fa-copy"></i> Copy</button>
          <button class="msg-action-btn speak-btn"><i class="fa-solid fa-volume-high"></i> Speak</button>
        </div>
      </div>
    `;

    container.appendChild(row);
    this.scrollToBottom();

    const bodyTarget = row.querySelector('.message-body');
    const copyBtn = row.querySelector('.copy-btn');
    const speakBtn = row.querySelector('.speak-btn');

    // Simulate word streaming
    const words = fullContent.split(' ');
    let currentIdx = 0;
    let accumulatedText = '';

    const interval = setInterval(() => {
      if (currentIdx < words.length) {
        accumulatedText += (currentIdx === 0 ? '' : ' ') + words[currentIdx];
        bodyTarget.innerHTML = this.parseMarkdown(accumulatedText);
        currentIdx++;
        this.scrollToBottom();
      } else {
        clearInterval(interval);
        // Highlight code blocks
        if (window.hljs) {
          bodyTarget.querySelectorAll('pre code').forEach(block => hljs.highlightElement(block));
        }

        // Trigger TTS if enabled
        if (this.speechSynthesisEnabled) {
          this.speakText(fullContent.replace(/[*#`]/g, ''));
        }
      }
    }, 40);

    if (copyBtn) {
      copyBtn.addEventListener('click', () => {
        navigator.clipboard.writeText(fullContent);
        copyBtn.innerHTML = '<i class="fa-solid fa-check text-gold"></i> Copied!';
        setTimeout(() => copyBtn.innerHTML = '<i class="fa-regular fa-copy"></i> Copy', 2000);
      });
    }

    if (speakBtn) {
      speakBtn.addEventListener('click', () => {
        this.speakText(fullContent.replace(/[*#`]/g, ''));
      });
    }
  }

  appendSystemNotification(text) {
    const container = document.getElementById('chat-messages');
    if (!container) return;

    const notif = document.createElement('div');
    notif.className = 'system-notification';
    notif.style.textAlign = 'center';
    notif.style.fontSize = '0.75rem';
    notif.style.color = 'var(--text-gold)';
    notif.style.margin = '6px 0';
    notif.style.opacity = '0.85';

    notif.innerHTML = `<i class="fa-solid fa-shield-halved"></i> ${text}`;
    container.appendChild(notif);
    this.scrollToBottom();
  }

  parseMarkdown(text) {
    if (window.marked) {
      return marked.parse(text);
    }
    return text.replace(/\n/g, '<br>');
  }

  scrollToBottom() {
    const container = document.getElementById('chat-messages');
    if (container) {
      container.scrollTop = container.scrollHeight;
    }
  }

  speakText(text) {
    if (!('speechSynthesis' in window)) return;

    window.speechSynthesis.cancel(); // cancel ongoing speech
    const utterance = new SpeechSynthesisUtterance(text);
    utterance.rate = 0.95;
    utterance.pitch = 1.0;
    
    // Prefer warm natural UK/US voices if available
    const voices = window.speechSynthesis.getVoices();
    const preferredVoice = voices.find(v => v.name.includes('Daniel') || v.name.includes('Serena') || v.lang.startsWith('en-GB') || v.lang.startsWith('en-US'));
    if (preferredVoice) utterance.voice = preferredVoice;

    window.speechSynthesis.speak(utterance);
  }

  exportChatHistory() {
    const messages = document.querySelectorAll('.message-row');
    let exportText = '=== MAJESTY & CLAUDE CHAT EXPORT ===\n\n';

    messages.forEach(msg => {
      const author = msg.querySelector('.author-name')?.textContent || 'Unknown';
      const time = msg.querySelector('.message-timestamp')?.textContent || '';
      const text = msg.querySelector('.message-body')?.textContent || '';
      exportText += `[${time}] ${author}:\n${text}\n\n------------------------\n\n`;
    });

    const blob = new Blob([exportText], { type: 'text/plain' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `Old_Money_Claude_Chat_${Date.now()}.txt`;
    a.click();
    URL.revokeObjectURL(url);
  }
}

// Global launch on DOM ready
let claudeApp = null;
document.addEventListener('DOMContentLoaded', () => {
  claudeApp = new ClaudeApp();
});
