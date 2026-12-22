/*
 * AIRA Web grouped card map: description popovers for aira-map-card.
 *
 * CSS shows and hides the popover. This script keeps it inside the map, closes it on Escape,
 * keeps to one open popover, and skips it for touch and for descriptions that already fit.
 * It listens on the document, so cards added later work without any setup.
 */
(function () {
  'use strict';

  if (window.airaMapReady) { return; }
  window.airaMapReady = true;

  var MAX_WIDTH_REM = 20;
  var EDGE = 8;
  var active = null;

  function cardOf(target) {
    return target instanceof Element ? target.closest('.aira-map-card') : null;
  }

  function turnOff(card) {
    card.setAttribute('data-aira-map-popover', 'off');
    if (active === card) { active = null; }
  }

  function repeatsVisibleText(card, popover) {
    var description = card.querySelector('.aira-map-card__description');
    return !!description
      && description.textContent.trim() === popover.textContent.trim()
      && description.scrollHeight <= description.clientHeight + 1;
  }

  function place(card, popover) {
    var root = document.documentElement;
    var rem = parseFloat(getComputedStyle(root).fontSize) || 16;
    var cardBox = card.getBoundingClientRect();
    var map = card.closest('.aira-map') || card.closest('.aira-map__cards') || root;
    var mapBox = map.getBoundingClientRect();
    var min = Math.max(mapBox.left, EDGE);
    var max = Math.min(mapBox.right, root.clientWidth - EDGE);
    var width = Math.min(Math.max(cardBox.width, MAX_WIDTH_REM * rem), max - min);
    var left = Math.max(min, Math.min(cardBox.left, max - width));

    card.style.setProperty('--aira-map-popover-width', width + 'px');
    card.style.setProperty('--aira-map-popover-left', (left - cardBox.left - card.clientLeft) + 'px');

    // Open upward only when the popover doesn't fit below and does fit above.
    card.removeAttribute('data-aira-map-placement');
    var needed = popover.offsetHeight + EDGE;
    if (cardBox.bottom + needed > root.clientHeight && cardBox.top >= needed) {
      card.setAttribute('data-aira-map-placement', 'above');
    }
  }

  function open(card) {
    var popover = card.querySelector('.aira-map-card__popover');
    if (!popover) { return; }
    if (active && active !== card) { turnOff(active); }
    if (repeatsVisibleText(card, popover)) {
      turnOff(card);
      return;
    }
    card.removeAttribute('data-aira-map-popover');
    active = card;
    place(card, popover);
  }

  document.addEventListener('pointerover', function (event) {
    var card = cardOf(event.target);
    if (!card || card.contains(event.relatedTarget)) { return; }
    if (event.pointerType === 'touch') {
      turnOff(card);
    } else {
      open(card);
    }
  });

  document.addEventListener('pointerout', function (event) {
    var card = cardOf(event.target);
    if (!card || event.pointerType === 'touch' || card.contains(event.relatedTarget)) { return; }
    // A focused card stays closed after Escape until focus moves away.
    if (card === active && !card.matches(':focus-visible')) { active = null; }
  });

  document.addEventListener('focusin', function (event) {
    var card = cardOf(event.target);
    if (card && card.matches(':focus-visible')) { open(card); }
  });

  document.addEventListener('focusout', function (event) {
    var card = cardOf(event.target);
    if (card && card === active && !card.matches(':hover')) { active = null; }
  });

  document.addEventListener('keydown', function (event) {
    if (event.key === 'Escape' && active) { turnOff(active); }
  });

  window.addEventListener('resize', function () {
    if (active) { open(active); }
  });
}());
