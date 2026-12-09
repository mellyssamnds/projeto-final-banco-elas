/* Ícones do Banco Elas: traço de 1,75px, cantos arredondados, grade de 24px.
   Os desenhos ficam no <svg> escondido do index.html (sprite) e são usados com <use>. */
function icone(nome, classe = "") {
    return `<svg class="icone ${classe}" aria-hidden="true" focusable="false"><use href="#i-${nome}"/></svg>`;
}
