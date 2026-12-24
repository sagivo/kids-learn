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

function setupChoices(selector, onChoose) {
  const buttons = document.querySelectorAll(`${selector} button`);
  for (const button of buttons) {
    button.addEventListener('click', () => {
      for (const option of buttons) option.setAttribute('aria-pressed', option === button);
      onChoose(button);
    });
  }
  onChoose(document.querySelector(`${selector} [aria-pressed="true"]`));
}

const examples = document.querySelectorAll('.examples');
setupChoices('.subjects', button => {
  for (const group of examples) group.hidden = group.id !== button.getAttribute('aria-controls');
});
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
const greeting = document.querySelector('.greeting');
const transcripts = {
  he: {
    ollie: 'שלום! אני אולי. איך קוראים לך?',
    pip: 'שלום! אני פיפ. איך קוראים לך?',
    clover: 'שלום! אני קלובר. איך קוראים לך?',
    maple: 'שלום! אני מייפל. איך קוראים לך?',
  },
  ru: {
    ollie: 'Привет! Меня зовут Олли. А тебя?',
    pip: 'Привет! Я Пип. Как тебя зовут?',
    clover: 'Привет! Я Кловер. Как тебя зовут?',
    maple: 'Привет! Я Мейпл. Как тебя зовут?',
  },
};
function stopSpeaking() {
  document.querySelector('.speaking')?.classList.remove('speaking');
}
voice.addEventListener('ended', stopSpeaking);
setupChoices('.languages', button => {
  voice.pause();
  stopSpeaking();
  greeting.lang = button.lang;
  greeting.textContent = '';
});
document.querySelector('#listen').hidden = false;
for (const buddy of document.querySelectorAll('.guides button')) {
  buddy.disabled = false;
  buddy.addEventListener('click', () => {
    stopSpeaking();
    buddy.classList.add('speaking');
    const name = buddy.dataset.name;
    const lang = greeting.lang;
    greeting.textContent = lang === 'en'
      ? `Hi, I’m ${buddy.textContent.trim()}! What’s your name?`
      : transcripts[lang][name];
    voice.src = `voices/${name}${lang === 'en' ? '' : `-${lang}`}.mp3`;
    voice.play().catch(error => {
      if (error.name !== 'AbortError') stopSpeaking();
    });
  });
}
