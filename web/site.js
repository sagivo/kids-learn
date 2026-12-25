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

const subjects = document.querySelectorAll('.subjects button');
const examples = document.querySelectorAll('.examples');
function showSubject(button) {
  for (const option of subjects) option.setAttribute('aria-pressed', option === button);
  for (const group of examples) group.hidden = group.id !== button.getAttribute('aria-controls');
}
for (const button of subjects) button.addEventListener('click', () => showSubject(button));
showSubject(subjects[0]);
document.querySelector('.subjects').hidden = false;

const tour = document.querySelector('.tour');
const dialog = document.querySelector('dialog');
const slide = dialog.querySelector('.slide');
const slides = document.querySelectorAll('.examples article');
let index;
function showSlide(n) {
  index = (n + slides.length) % slides.length;
  const example = slides[index];
  const image = example.querySelector('img');
  slide.src = image.src;
  slide.alt = image.alt;
  document.querySelector('#slide-title').textContent = example.querySelector('h3').textContent;
  dialog.querySelector('.caption').textContent = example.querySelector('p').textContent;
  dialog.querySelector('.position').textContent = `${index + 1} / ${slides.length}`;
}
function openTour(start) {
  showSlide(start);
  dialog.showModal();
  dialog.dispatchEvent(new Event('tour-opened'));
}
if (dialog.showModal) {
  tour.hidden = false;
  tour.addEventListener('click', () => openTour(0));
  slides.forEach((example, i) => {
    const link = example.querySelector('a');
    link.setAttribute('aria-haspopup', 'dialog');
    link.addEventListener('click', event => {
      if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
      event.preventDefault();
      openTour(i);
    });
  });
}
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
const transcript = document.querySelector('.transcript');
const transcripts = {
  en: 'Pip has one ball. Maple brings one more. Do we add, or take away?',
  he: 'לפיפ יש כדור אחד. מייפל מביאה עוד אחד. מה נעשה? נוסיף או נוריד?',
  ru: 'У Пипа один мяч. А вот и Мейпл с ещё одним мячом. Прибавим или уберём?',
};
transcript.textContent = transcripts.en;
const languages = document.querySelectorAll('.languages button');
document.querySelector('.languages').hidden = false;
document.querySelector('#play-hint').hidden = false;
function setPlaying(active) {
  for (const button of languages) button.setAttribute('aria-pressed', button === active);
}
voice.addEventListener('ended', () => setPlaying(null));
for (const button of languages) {
  button.addEventListener('click', async () => {
    voice.pause();
    if (button.getAttribute('aria-pressed') === 'true') {
      setPlaying(null);
      return;
    }
    setPlaying(button);
    transcript.lang = button.lang;
    transcript.textContent = transcripts[button.lang];
    voice.src = `voices/math-${button.lang}.mp3`;
    try {
      await voice.play();
    } catch (error) {
      if (error.name === 'AbortError') return;
      setPlaying(null);
      transcript.lang = 'en';
      transcript.textContent = 'Couldn’t play the audio. Tap a language to try again.';
    }
  });
}
