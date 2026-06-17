"use strict";
// Codigo gerado automaticamente a partir da linguagem PROGRAMA...FIM

let __dados = null;
let __idx = 0;
function ler() {
    if (__dados === null) {
        __dados = require("fs").readFileSync(0, "utf8").trim().split(/\s+/).filter(function (s) { return s.length > 0; });
    }
    return Number(__dados[__idx++]);
}

let n = 0;
let i = 0;
let fat = 0;
let soma = 0;
let resto = 0;
n = ler();
fat = 1;
for (i = 1; i <= n; i++) {
    fat = fat*i;
}
console.log(fat);
soma = 0;
i = 1;
while (i <= n) {
    soma = soma+i;
    i = i+1;
}
console.log(soma);
if (soma > 10) {
    console.log(1);
}
else {
    console.log(0);
}
resto = n%2;
if (false) {
}
else if (resto === 0) {
    console.log(2);
}
else if (resto === 1) {
    console.log(3);
}
for (let __i0 = 0; __i0 < 3; __i0++) {
    console.log(n);
}
i = 0;
do {
    i = i+1;
    console.log(i);
} while (!(i >= 3));
