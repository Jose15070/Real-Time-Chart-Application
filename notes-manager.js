/**
 * 12-Hour Ephemeral Notes Manager (Instagram Style)
 * Handles posting, rendering, timer calculations, and 12-hour auto-expiration.
 */

const TWELVE_HOURS_MS = 12 * 60 * 60 * 1000;
const STORAGE_KEY = 'old_money_ephemeral_notes_v1';

class NotesManager {
  constructor() {
    this.notes = [];
    this.selectedMood = '☕';
    this.init();
  }

  init() {
    this.loadNotes();
    this.setupEventListeners();
    this.renderNotes();
    
    // Periodically update timer badges every minute
    setInterval(() => {
      this.loadNotes();
      this.renderNotes();
    }, 60000);
  }

  loadNotes() {
    const raw = localStorage.getItem(STORAGE_KEY);
    let loaded = [];
    if (raw) {
      try {
        loaded = JSON.parse(raw);
      } catch (e) {
        console.error('Failed to parse notes:', e);
      }
    }

    // Filter out expired notes (> 12 hours old)
    const now = Date.now();
    this.notes = loaded.filter(note => (now - note.createdAt) < TWELVE_HOURS_MS);

    // If no active user notes, populate default Old Money AI contact notes
    if (this.notes.length === 0) {
      this.notes = [
        {
          id: 'note_1',
          author: 'Claude AI',
          text: 'Contemplating strategic market vision 📜',
          mood: '📜',
          avatar: 'CL',
          createdAt: now - (1 * 60 * 60 * 1000) // 1 hr ago
        },
        {
          id: 'note_2',
          author: 'Lady Eleanor',
          text: 'Sipping Earl Grey in the conservatory ☕',
          mood: '☕',
          avatar: 'LE',
          createdAt: now - (3 * 60 * 60 * 1000 + 15 * 60 * 1000) // 3h 15m ago
        },
        {
          id: 'note_3',
          author: 'Lord Sterling',
          text: 'Polo match victory tonight 👑',
          mood: '👑',
          avatar: 'LS',
          createdAt: now - (5 * 60 * 60 * 1000 + 40 * 60 * 1000) // 5h 40m ago
        },
        {
          id: 'note_4',
          author: 'Baron Vance',
          text: 'Investing in renewable thermal energy 🔥',
          mood: '🔥',
          avatar: 'BV',
          createdAt: now - (9 * 60 * 60 * 1000) // 9 hrs ago
        }
      ];
      this.saveNotes();
    }
  }

  saveNotes() {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(this.notes));
  }

  setupEventListeners() {
    // Open Modal
    const openBtn = document.getElementById('open-note-modal-btn');
    const addCard = document.getElementById('add-note-card');
    const modal = document.getElementById('note-modal');
    const closeBtn = document.getElementById('close-note-modal');
    const cancelBtn = document.getElementById('cancel-note-btn');
    const submitBtn = document.getElementById('submit-note-btn');
    const input = document.getElementById('note-text-input');
    const charCounter = document.getElementById('char-counter');
    const expirePreview = document.getElementById('expire-preview-time');

    const openModalFunc = () => {
      modal.classList.remove('hidden');
      if (input) input.value = '';
      if (charCounter) charCounter.textContent = '0/60';
      if (expirePreview) {
        const targetTime = new Date(Date.now() + TWELVE_HOURS_MS);
        expirePreview.textContent = targetTime.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
      }
    };

    if (openBtn) openBtn.addEventListener('click', openModalFunc);
    if (addCard) addCard.addEventListener('click', openModalFunc);

    const closeModalFunc = () => modal.classList.add('hidden');
    if (closeBtn) closeBtn.addEventListener('click', closeModalFunc);
    if (cancelBtn) cancelBtn.addEventListener('click', closeModalFunc);

    // Input counter
    if (input) {
      input.addEventListener('input', (e) => {
        charCounter.textContent = `${e.target.value.length}/60`;
      });
    }

    // Mood Selector Chips
    const moodChips = document.querySelectorAll('.mood-chip');
    moodChips.forEach(chip => {
      chip.addEventListener('click', () => {
        moodChips.forEach(c => c.classList.remove('active'));
        chip.classList.add('active');
        this.selectedMood = chip.dataset.mood || '☕';
      });
    });

    // Submit Note
    if (submitBtn) {
      submitBtn.addEventListener('click', () => {
        const text = input ? input.value.trim() : '';
        if (!text) {
          alert('Please enter a note before posting!');
          return;
        }

        const newNote = {
          id: 'note_' + Date.now(),
          author: 'You',
          text: `${this.selectedMood} ${text}`,
          mood: this.selectedMood,
          avatar: 'YOU',
          createdAt: Date.now()
        };

        // Add to top of array
        this.notes.unshift(newNote);
        this.saveNotes();
        this.renderNotes();
        closeModalFunc();
      });
    }
  }

  getRemainingTimeFormatted(createdAt) {
    const elapsed = Date.now() - createdAt;
    const remainingMs = TWELVE_HOURS_MS - elapsed;
    if (remainingMs <= 0) return 'Expired';

    const hours = Math.floor(remainingMs / (1000 * 60 * 60));
    const mins = Math.floor((remainingMs % (1000 * 60 * 60)) / (1000 * 60));

    if (hours > 0) {
      return `${hours}h ${mins}m`;
    }
    return `${mins}m left`;
  }

  renderNotes() {
    const carousel = document.getElementById('notes-carousel');
    if (!carousel) return;

    // Keep the "Add Note" card as first element
    const addCard = document.getElementById('add-note-card');
    carousel.innerHTML = '';
    if (addCard) carousel.appendChild(addCard);

    // Render each active note
    this.notes.forEach(note => {
      const remainingStr = this.getRemainingTimeFormatted(note.createdAt);

      const noteCard = document.createElement('div');
      noteCard.className = 'note-card';
      noteCard.title = `${note.author}: "${note.text}" (${remainingStr} remaining)`;

      noteCard.innerHTML = `
        <div class="note-bubble">${note.text}</div>
        <div class="avatar-wrapper">
          <div class="avatar ${note.author === 'You' ? 'user-avatar' : ''}">${note.avatar}</div>
        </div>
        <span class="note-username">${note.author}</span>
        <span class="timer-badge"><i class="fa-regular fa-clock"></i> ${remainingStr}</span>
      `;

      // Click note to insert as context prompt into chat
      noteCard.addEventListener('click', () => {
        const chatInput = document.getElementById('chat-input');
        if (chatInput) {
          chatInput.value = `Regarding ${note.author}'s note: "${note.text}" — `;
          chatInput.focus();
        }
      });

      carousel.appendChild(noteCard);
    });
  }
}

// Instantiate on DOM load
let notesManager = null;
document.addEventListener('DOMContentLoaded', () => {
  notesManager = new NotesManager();
});
