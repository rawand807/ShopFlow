/* ShopFlow – petits comportements sans dépendance */
document.addEventListener('DOMContentLoaded', function () {

  // Filtres : repliés sur mobile, ouverts sur ordinateur.
  var panel = document.getElementById('filters-panel');
  if (panel && window.matchMedia('(max-width: 1000px)').matches) {
    panel.removeAttribute('open');
  }

  // Champs qui envoient leur formulaire dès qu'ils changent (tri, quantité du panier).
  document.querySelectorAll('[data-autosubmit]').forEach(function (el) {
    el.addEventListener('change', function () {
      if (el.form) { el.form.submit(); }
    });
  });

  // Confirmation avant une action destructive : <form data-confirm="Question ?">
  document.querySelectorAll('form[data-confirm]').forEach(function (form) {
    form.addEventListener('submit', function (e) {
      var message = form.getAttribute('data-confirm');
      if (message && !window.confirm(message)) { e.preventDefault(); }
    });
  });

  // Galerie de la fiche produit : clic sur une vignette = grande photo.
  document.querySelectorAll('[data-gallery]').forEach(function (gallery) {
    var main = gallery.querySelector('#gallery-main');
    var thumbs = gallery.querySelectorAll('.thumb');
    thumbs.forEach(function (thumb, i) {
      if (i === 0) { thumb.classList.add('active'); }
      thumb.addEventListener('click', function () {
        if (main) { main.src = thumb.getAttribute('data-src'); }
        thumbs.forEach(function (t) { t.classList.remove('active'); });
        thumb.classList.add('active');
      });
    });
  });

  // Message de stock sous le sélecteur de pointure.
  var hint = document.querySelector('[data-size-hint]');
  if (hint) {
    document.querySelectorAll('.sizes input[name="variantId"]').forEach(function (radio) {
      radio.addEventListener('change', function () {
        var stock = parseInt(radio.getAttribute('data-stock'), 10);
        var label = radio.nextElementSibling ? radio.nextElementSibling.textContent : '';
        hint.classList.toggle('low', stock <= 3);
        hint.textContent = stock <= 3
          ? 'Pointure ' + label + ' : plus que ' + stock + ' paire' + (stock > 1 ? 's' : '') + ' !'
          : 'Pointure ' + label + ' : en stock.';
      });
    });
  }
});
