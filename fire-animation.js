/**
 * Fire Animation Canvas Engine
 * Renders rising warm embers, floating golden sparks, and atmospheric flame glows.
 */

class FireAnimationEngine {
  constructor(canvasId) {
    this.canvas = document.getElementById(canvasId);
    if (!this.canvas) return;
    
    this.ctx = this.canvas.getContext('2d');
    this.particles = [];
    this.numParticles = 75;
    this.isActive = true;
    this.intensity = 0.6; // 0.1 to 1.0

    this.init();
  }

  init() {
    this.resizeCanvas();
    window.addEventListener('resize', () => this.resizeCanvas());

    // Populate initial particles
    for (let i = 0; i < this.numParticles; i++) {
      this.particles.push(this.createParticle(true));
    }

    this.animate();
  }

  resizeCanvas() {
    this.canvas.width = window.innerWidth;
    this.canvas.height = window.innerHeight;
  }

  createParticle(randomY = false) {
    const x = Math.random() * this.canvas.width;
    const y = randomY ? Math.random() * this.canvas.height : this.canvas.height + Math.random() * 50;
    
    const size = (Math.random() * 3 + 1) * (this.intensity * 1.2);
    const speedY = (Math.random() * 1.5 + 0.6) * (this.intensity * 1.3);
    const speedX = (Math.random() - 0.5) * 0.8;
    
    // Fire palette: Deep Flame Orange, Warm Amber, Royal Gold, Soft Red
    const colors = [
      'rgba(255, 69, 0, ',    // Flame Red-Orange
      'rgba(255, 140, 0, ',   // Dark Orange
      'rgba(255, 175, 0, ',   // Warm Gold
      'rgba(212, 175, 55, ',  // Royal Gold
      'rgba(255, 215, 0, '    // Gold Spark
    ];
    
    const baseColor = colors[Math.floor(Math.random() * colors.length)];
    const opacity = Math.random() * 0.7 + 0.3;
    const maxLife = Math.random() * 200 + 100;

    return {
      x,
      y,
      size,
      speedX,
      speedY,
      baseColor,
      opacity,
      life: 0,
      maxLife,
      wobble: Math.random() * Math.PI * 2,
      wobbleSpeed: Math.random() * 0.05 + 0.02
    };
  }

  animate() {
    if (!this.ctx) return;

    this.ctx.clearRect(0, 0, this.canvas.width, this.canvas.height);

    if (this.isActive) {
      // Atmospheric bottom heat glow
      const gradient = this.ctx.createLinearGradient(0, this.canvas.height, 0, this.canvas.height - 180);
      gradient.addColorStop(0, `rgba(255, 69, 0, ${0.15 * this.intensity})`);
      gradient.addColorStop(0.5, `rgba(212, 175, 55, ${0.05 * this.intensity})`);
      gradient.addColorStop(1, 'transparent');

      this.ctx.fillStyle = gradient;
      this.ctx.fillRect(0, this.canvas.height - 180, this.canvas.width, 180);

      // Render Particles
      for (let i = 0; i < this.particles.length; i++) {
        let p = this.particles[i];

        p.life++;
        p.wobble += p.wobbleSpeed;
        p.x += p.speedX + Math.sin(p.wobble) * 0.4;
        p.y -= p.speedY;

        // Fade out as particle travels upwards or ages
        const lifeRatio = p.life / p.maxLife;
        const currentOpacity = p.opacity * (1 - lifeRatio);

        if (currentOpacity > 0) {
          this.ctx.beginPath();
          this.ctx.arc(p.x, p.y, p.size, 0, Math.PI * 2);
          this.ctx.fillStyle = `${p.baseColor}${currentOpacity})`;
          
          // Soft radial glow around embers
          this.ctx.shadowBlur = p.size * 3;
          this.ctx.shadowColor = p.baseColor + '0.8)';
          
          this.ctx.fill();
          this.ctx.shadowBlur = 0; // reset shadow
        }

        // Reset dead or offscreen particles
        if (p.life >= p.maxLife || p.y < -10 || currentOpacity <= 0) {
          this.particles[i] = this.createParticle(false);
        }
      }
    }

    requestAnimationFrame(() => this.animate());
  }

  setIntensity(val) {
    this.intensity = val / 100;
  }

  toggle(state) {
    this.isActive = state !== undefined ? state : !this.isActive;
    return this.isActive;
  }
}

// Global initialization when DOM is ready
let fireEngine = null;
document.addEventListener('DOMContentLoaded', () => {
  fireEngine = new FireAnimationEngine('fire-canvas');

  // Toggle button in header
  const toggleBtn = document.getElementById('toggle-fire-btn');
  const statusSpan = document.getElementById('fire-status');
  if (toggleBtn) {
    toggleBtn.addEventListener('click', () => {
      const active = fireEngine.toggle();
      statusSpan.textContent = active ? 'ON' : 'OFF';
      toggleBtn.classList.toggle('active', active);
    });
  }

  // Intensity slider in sidebar
  const intensitySlider = document.getElementById('fire-intensity-slider');
  if (intensitySlider) {
    intensitySlider.addEventListener('input', (e) => {
      fireEngine.setIntensity(e.target.value);
    });
  }
});
