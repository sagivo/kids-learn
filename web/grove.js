const menu = document.querySelector('.menu');
menu.hidden = false;
function closeMenu() {
  menu.setAttribute('aria-expanded', 'false');
}
menu.addEventListener('click', () => {
  menu.setAttribute('aria-expanded', menu.getAttribute('aria-expanded') !== 'true');
});
document.addEventListener('click', event => {
  if (!menu.contains(event.target)) closeMenu();
});
document.addEventListener('keydown', event => {
  if (event.key === 'Escape' && menu.getAttribute('aria-expanded') === 'true') {
    closeMenu();
    menu.focus();
  }
});

const install = document.querySelector('#install');
function showInstall() {
  install.open = true;
}
document.querySelector('a[href="#install"]').addEventListener('click', showInstall);
if (location.hash === '#install') showInstall();

const tour = document.querySelector('.tour');
const dialog = document.querySelector('dialog');
const slide = dialog.querySelector('.slide');
const slides = [
  ['tracing', 'Trace a letter', 'Pip shows how to draw a capital A.'],
  ['building', 'Build a word', 'Put the letters in order to spell cat.'],
  ['story', 'Read a story', 'Follow the highlighted word as the guide reads aloud.'],
  ['counting', 'Count the apples', 'Tap each apple, then pick the matching number.'],
  ['adding', 'Add two groups', 'Join two groups and count how many there are in all.'],
];
let index;
function showSlide(n) {
  index = (n + slides.length) % slides.length;
  const [name, title, description] = slides[index];
  slide.src = `assets/${name}.webp`;
  slide.alt = description;
  document.querySelector('#slide-title').textContent = title;
  dialog.querySelector('.position').textContent = `${index + 1} / ${slides.length}`;
}
if (dialog.showModal) tour.hidden = false;
tour.addEventListener('click', () => {
  showSlide(0);
  dialog.showModal();
});
dialog.querySelector('.next').addEventListener('click', () => showSlide(index + 1));
dialog.querySelector('.prev').addEventListener('click', () => showSlide(index - 1));
dialog.querySelector('.close').addEventListener('click', () => dialog.close());
dialog.addEventListener('keydown', event => {
  if (event.key === 'ArrowLeft') showSlide(index - 1);
  if (event.key === 'ArrowRight') showSlide(index + 1);
});
dialog.addEventListener('click', event => {
  if (event.target === dialog) dialog.close();
});

const voice = new Audio();
const greeting = document.querySelector('.greeting');
function stopSpeaking() {
  document.querySelector('.speaking')?.classList.remove('speaking');
}
voice.addEventListener('ended', stopSpeaking);
document.querySelector('#listen').hidden = false;
for (const buddy of document.querySelectorAll('.guides button')) {
  buddy.disabled = false;
  buddy.addEventListener('click', () => {
    stopSpeaking();
    buddy.classList.add('speaking');
    greeting.textContent = `“Hi, I’m ${buddy.textContent.trim()}! What’s your name?”`;
    voice.src = `voices/${buddy.dataset.name}.mp3`;
    voice.play().catch(error => {
      if (error.name !== 'AbortError') stopSpeaking();
    });
  });
}
