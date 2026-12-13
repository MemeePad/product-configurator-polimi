import {
    addChild,
    addSkuLink,
    createCompositeProduct,
    createSimpleProduct,
    createSku,
    deleteProduct,
    deleteSku,
    loadDashboard,
    loadDetail,
    removeChild,
    removeSkuLink,
    updateProduct,
    updateSku
} from "./api.js?v=20260519_3";
import { escapeHtml, formatPrice, mountMessage } from "../shared/dom.js?v=20260519_1";

const app = document.getElementById("app");
let currentSearchQuery = "";
let currentDashboard = null;
let selectedEntity = null;
let selectedDetail = null;
const pendingProductEdits = new Map();
let currentProductsPage = 1;
let currentSkusPage = 1;
const TABLE_PAGE_SIZE = 10;

let compositeDraft = null;
let draftUndoStack = [];
let draftRedoStack = [];

function paginate(items, page, pageSize = TABLE_PAGE_SIZE) {
    const total = items.length;
    const maxPage = Math.max(1, Math.ceil(total / pageSize));
    const safePage = Math.min(Math.max(1, page), maxPage);
    const from = Math.min((safePage - 1) * pageSize, total);
    const to = Math.min(from + pageSize, total);
    return {
        page: safePage,
        total,
        items: items.slice(from, to),
        hasPreviousPage: safePage > 1,
        hasNextPage: to < total
    };
}

function deepClone(value) {
    if (value === null || value === undefined) {
        return value;
    }
    return JSON.parse(JSON.stringify(value));
}

function toNumber(value, fallback = 0) {
    const numeric = Number(value);
    return Number.isFinite(numeric) ? numeric : fallback;
}

function uniqueValues(values) {
    return [...new Set(values)];
}

function isIntegerCode(value) {
    return /^[0-9]+$/.test(String(value || "").trim());
}

function toSortedSkuOptionsFromMap(map) {
    return [...map.values()]
        .sort((a, b) => {
            const aNum = Number(a.code);
            const bNum = Number(b.code);
            if (Number.isFinite(aNum) && Number.isFinite(bNum)) {
                return bNum - aNum;
            }
            return String(b.code).localeCompare(String(a.code));
        })
        .map(sku => ({
            value: sku.code,
            label: `${sku.code} - ${sku.name} (${formatPrice(sku.price)})`
        }));
}

function toSortedSkuOptionsFromDashboard() {
    return (currentDashboard?.skus || [])
        .slice()
        .sort((a, b) => {
            const aNum = Number(a.code);
            const bNum = Number(b.code);
            if (Number.isFinite(aNum) && Number.isFinite(bNum)) {
                return bNum - aNum;
            }
            return String(b.code).localeCompare(String(a.code));
        })
        .map(sku => ({
            value: sku.code,
            label: `${sku.code} - ${sku.name} (${formatPrice(sku.price)})`
        }));
}

function openFormDialog({ title, fields, submitLabel = "Conferma" }) {
    return new Promise(resolve => {
        const dialog = document.createElement("dialog");
        dialog.className = "inline-dialog";

        const fieldsHtml = fields.map(field => {
            if (field.type === "multiselect") {
                const options = (field.options || []).map(opt => `
                    <option value="${escapeHtml(String(opt.value))}">
                        ${escapeHtml(String(opt.label))}
                    </option>
                `).join("");
                return `
                    <label>${escapeHtml(field.label)}
                        <select name="${escapeHtml(field.name)}" multiple size="${escapeHtml(String(field.size || 8))}">
                            ${options}
                        </select>
                    </label>
                `;
            }

            if (field.type === "textarea") {
                return `
                    <label>${escapeHtml(field.label)}
                        <textarea name="${escapeHtml(field.name)}" rows="${escapeHtml(String(field.rows || 3))}">${escapeHtml(String(field.value || ""))}</textarea>
                    </label>
                `;
            }

            const type = field.type || "text";
            const required = field.required ? "required" : "";
            const min = field.min !== undefined ? `min="${escapeHtml(String(field.min))}"` : "";
            const step = field.step !== undefined ? `step="${escapeHtml(String(field.step))}"` : "";
            const pattern = field.pattern ? `pattern="${escapeHtml(field.pattern)}"` : "";
            const titleAttr = field.title ? `title="${escapeHtml(field.title)}"` : "";
            return `
                <label>${escapeHtml(field.label)}
                    <input type="${escapeHtml(type)}" name="${escapeHtml(field.name)}" value="${escapeHtml(String(field.value || ""))}" ${required} ${min} ${step} ${pattern} ${titleAttr}>
                </label>
            `;
        }).join("");

        dialog.innerHTML = `
            <form method="dialog" class="compact-form action-form dialog-form">
                <h3>${escapeHtml(title)}</h3>
                ${fieldsHtml}
                <div class="tree-node-actions">
                    <button type="submit" value="confirm">${escapeHtml(submitLabel)}</button>
                    <button type="button" id="dialogCancelBtn">Annulla</button>
                </div>
            </form>
        `;

        const closeAndCleanup = result => {
            if (dialog.open) {
                dialog.close();
            }
            dialog.remove();
            resolve(result);
        };

        dialog.querySelector("#dialogCancelBtn")?.addEventListener("click", () => closeAndCleanup(null));

        dialog.querySelector("form")?.addEventListener("submit", event => {
            event.preventDefault();
            const data = {};
            for (const field of fields) {
                const control = dialog.querySelector(`[name="${CSS.escape(field.name)}"]`);
                if (!control) {
                    data[field.name] = "";
                    continue;
                }

                if (field.type === "multiselect") {
                    data[field.name] = [...control.selectedOptions].map(opt => opt.value);
                } else {
                    data[field.name] = String(control.value || "").trim();
                }
            }
            closeAndCleanup(data);
        });

        document.body.appendChild(dialog);
        dialog.showModal();
    });
}

function normalizeDraftSku(sku) {
    return {
        code: String(sku.code || "").trim(),
        name: String(sku.name || "").trim(),
        price: toNumber(sku.price, 0),
        photo: sku.photo ? String(sku.photo).trim() : "",
        technicalDescription: sku.technicalDescription ? String(sku.technicalDescription).trim() : "",
        isNew: Boolean(sku.isNew)
    };
}

function normalizeDraftNode(node) {
    const normalized = {
        code: String(node.code || "").trim(),
        name: String(node.name || "").trim(),
        type: node.type === "SIMPLE" ? "SIMPLE" : "COMPOSITE",
        description: node.description ? String(node.description).trim() : "",
        children: [],
        skus: [],
        minPrice: 0,
        maxPrice: 0
    };

    if (normalized.type === "COMPOSITE") {
        normalized.children = Array.isArray(node.children)
            ? node.children.map(normalizeDraftNode)
            : [];
    } else {
        normalized.skus = Array.isArray(node.skus)
            ? node.skus.map(normalizeDraftSku)
            : [];
    }

    return normalized;
}

function recomputeDraftRanges(node) {
    if (!node) {
        return { min: 0, max: 0 };
    }
    if (node.type === "SIMPLE") {
        const prices = (node.skus || []).map(s => toNumber(s.price, 0));
        if (prices.length === 0) {
            node.minPrice = 0;
            node.maxPrice = 0;
            return { min: 0, max: 0 };
        }
        node.minPrice = Math.min(...prices);
        node.maxPrice = Math.max(...prices);
        return { min: node.minPrice, max: node.maxPrice };
    }

    const childRanges = (node.children || []).map(recomputeDraftRanges);
    node.minPrice = childRanges.reduce((sum, current) => sum + current.min, 0);
    node.maxPrice = childRanges.reduce((sum, current) => sum + current.max, 0);
    return { min: node.minPrice, max: node.maxPrice };
}

function collectDraftNodes(node, output = []) {
    if (!node) {
        return output;
    }
    output.push(node);
    for (const child of node.children || []) {
        collectDraftNodes(child, output);
    }
    return output;
}

function collectDraftLinks(node, output = []) {
    if (!node) {
        return output;
    }
    for (const child of node.children || []) {
        output.push({ parentCode: node.code, childCode: child.code });
        collectDraftLinks(child, output);
    }
    return output;
}

function existingProductCodeSet() {
    const set = new Set();
    for (const product of currentDashboard?.products || []) {
        set.add(product.code);
    }
    return set;
}

function hasDraftCode(code) {
    if (!compositeDraft?.tree || !code) {
        return false;
    }
    return collectDraftNodes(compositeDraft.tree).some(node => node.code === code);
}

function buildKnownSkuMap() {
    const map = new Map();
    for (const sku of currentDashboard?.skus || []) {
        map.set(sku.code, {
            code: sku.code,
            name: sku.name,
            price: toNumber(sku.price, 0),
            photo: sku.photo || "",
            technicalDescription: sku.technicalDescription || "",
            isNew: false
        });
    }

    if (compositeDraft?.tree) {
        for (const node of collectDraftNodes(compositeDraft.tree)) {
            if (node.type !== "SIMPLE") {
                continue;
            }
            for (const sku of node.skus || []) {
                map.set(sku.code, normalizeDraftSku(sku));
            }
        }
    }
    return map;
}

function findDraftNodeAndParent(code, node = compositeDraft?.tree, parent = null) {
    if (!node) {
        return null;
    }
    if (node.code === code) {
        return { node, parent };
    }
    for (const child of node.children || []) {
        const found = findDraftNodeAndParent(code, child, node);
        if (found) {
            return found;
        }
    }
    return null;
}

function nodeDepth(code, node = compositeDraft?.tree, depth = 1) {
    if (!node) {
        return -1;
    }
    if (node.code === code) {
        return depth;
    }
    for (const child of node.children || []) {
        const result = nodeDepth(code, child, depth + 1);
        if (result !== -1) {
            return result;
        }
    }
    return -1;
}

function beginCompositeDraftFromForm(payload) {
    const productCode = String(payload.productCode || "").trim();
    const productName = String(payload.productName || "").trim();
    const productDescription = String(payload.productDescription || "").trim();

    if (!productCode || !productName) {
        throw new Error("Code e Name del prodotto composto sono obbligatori");
    }
    if (!isIntegerCode(productCode)) {
        throw new Error("Il code del prodotto deve essere un intero");
    }
    if (existingProductCodeSet().has(productCode)) {
        throw new Error(`Il codice prodotto ${productCode} esiste gia nel database`);
    }

    compositeDraft = {
        mode: "create",
        tree: normalizeDraftNode({
            code: productCode,
            name: productName,
            type: "COMPOSITE",
            description: productDescription,
            children: []
        })
    };
    recomputeDraftRanges(compositeDraft.tree);
    draftUndoStack = [null];
    draftRedoStack = [];
}

function applyDraftMutation(label, mutator) {
    if (!compositeDraft) {
        throw new Error("Nessuna bozza prodotto composto attiva");
    }

    const before = deepClone(compositeDraft);
    draftUndoStack.push(before);
    draftRedoStack = [];

    const done = mutator(compositeDraft);
    if (done === false) {
        draftUndoStack.pop();
        return;
    }

    recomputeDraftRanges(compositeDraft.tree);
    render();
    mountMessage(document.getElementById("message"), label);
}

function undoDraft() {
    if (draftUndoStack.length === 0) {
        mountMessage(document.getElementById("message"), "Nessuna operazione da annullare", true);
        return;
    }

    draftRedoStack.push(deepClone(compositeDraft));
    const previous = draftUndoStack.pop();
    compositeDraft = previous ? deepClone(previous) : null;
    if (compositeDraft) {
        recomputeDraftRanges(compositeDraft.tree);
    }
    render();
    mountMessage(document.getElementById("message"), "Undo eseguito");
}

function redoDraft() {
    if (draftRedoStack.length === 0) {
        mountMessage(document.getElementById("message"), "Nessuna operazione da ripristinare", true);
        return;
    }

    draftUndoStack.push(deepClone(compositeDraft));
    compositeDraft = deepClone(draftRedoStack.pop());
    recomputeDraftRanges(compositeDraft.tree);
    render();
    mountMessage(document.getElementById("message"), "Redo eseguito");
}

function cancelDraft() {
    compositeDraft = null;
    draftUndoStack = [];
    draftRedoStack = [];
    render();
    mountMessage(document.getElementById("message"), "Bozza annullata");
}

function validateDraftForSave(root) {
    if (!root || root.type !== "COMPOSITE") {
        throw new Error("Bozza non valida");
    }

    const productCodes = new Set();
    let maxDepth = 1;

    function walk(node, depth) {
        if (!node.code || !node.name) {
            throw new Error("Ogni prodotto deve avere code e name");
        }
        if (!isIntegerCode(node.code)) {
            throw new Error(`Il code prodotto deve essere intero: ${node.code}`);
        }
        if (productCodes.has(node.code)) {
            throw new Error(`Codice prodotto duplicato nella bozza: ${node.code}`);
        }
        productCodes.add(node.code);
        maxDepth = Math.max(maxDepth, depth);

        if (node.type === "SIMPLE") {
            if (!node.skus || node.skus.length === 0) {
                throw new Error(`Il prodotto semplice ${node.code} deve avere almeno una SKU`);
            }
            const skuCodes = new Set();
            for (const sku of node.skus) {
                if (!sku.code || !sku.name) {
                    throw new Error(`SKU non valida nel prodotto ${node.code}`);
                }
                if (!isIntegerCode(sku.code)) {
                    throw new Error(`Il code SKU deve essere intero: ${sku.code}`);
                }
                if (skuCodes.has(sku.code)) {
                    throw new Error(`SKU duplicata in ${node.code}: ${sku.code}`);
                }
                skuCodes.add(sku.code);
                if (toNumber(sku.price, -1) < 0) {
                    throw new Error(`Prezzo SKU negativo: ${sku.code}`);
                }
            }
            return;
        }

        for (const child of node.children || []) {
            walk(child, depth + 1);
        }
    }

    walk(root, 1);

    if (maxDepth > 4) {
        throw new Error("Profondita massima superata: massimo 4 livelli incluso il root");
    }

    const existingProducts = existingProductCodeSet();
    for (const code of productCodes) {
        if (existingProducts.has(code)) {
            throw new Error(`Il codice prodotto ${code} esiste gia nel database`);
        }
    }

    const existingSkuCodes = new Set((currentDashboard?.skus || []).map(s => s.code));
    for (const node of collectDraftNodes(root)) {
        if (node.type !== "SIMPLE") {
            continue;
        }
        for (const sku of node.skus || []) {
            if (sku.isNew && existingSkuCodes.has(sku.code)) {
                throw new Error(`La nuova SKU ${sku.code} esiste gia nel database`);
            }
        }
    }
}

function renderProductNode(node, parentCode) {
    const isComposite = node.type === "COMPOSITE";
    const editableName = pendingProductEdits.has(`${node.code}:productName`)
        ? pendingProductEdits.get(`${node.code}:productName`)
        : node.name;
    const editableDescription = pendingProductEdits.has(`${node.code}:productDescription`)
        ? pendingProductEdits.get(`${node.code}:productDescription`)
        : (node.description || "");

    const simpleSkus = (node.skus || []).map(s => `
        <li>
            ${escapeHtml(s.code)} - ${escapeHtml(s.name)} (${escapeHtml(formatPrice(s.price))})
            <button type="button" class="unlinkSkuBtn" data-product-code="${escapeHtml(node.code)}" data-sku-code="${escapeHtml(s.code)}">- RIMUOVI</button>
            <button type="button" class="deleteSkuBtn" data-sku-code="${escapeHtml(s.code)}">-* ELIMINA SKU</button>
        </li>
    `).join("");

    const children = (node.children || []).map(child => renderProductNode(child, node.code)).join("");
    const removeFromParentButton = parentCode
        ? `<button type="button" class="removeChildBtn" data-child-code="${escapeHtml(node.code)}">- RIMUOVI DAL PADRE</button>`
        : "";

    const addMenu = isComposite
        ? `
            <select class="addChildType" data-parent-code="${escapeHtml(node.code)}">
                <option value="composite">Sottoprodotto composto</option>
                <option value="simple">Sottoprodotto semplice</option>
            </select>
            <button type="button" class="addChildBtn" data-parent-code="${escapeHtml(node.code)}">+</button>
        `
        : `
            <select class="addSkuType" data-product-code="${escapeHtml(node.code)}">
                <option value="new">Nuova SKU</option>
                <option value="existing">SKU esistente</option>
            </select>
            <button type="button" class="addSkuBtn" data-product-code="${escapeHtml(node.code)}">+</button>
        `;

    return `
        <li>
            <div class="tree-node-header">
                <strong>${escapeHtml(node.code)}</strong> -
                <span class="editable-product" data-code="${escapeHtml(node.code)}" data-field="productName">${escapeHtml(editableName)}</span>
                <span>(${escapeHtml(node.type)})</span>
                <span class="editable-product" data-code="${escapeHtml(node.code)}" data-field="productDescription">${escapeHtml(editableDescription) || "-"}</span>
                <span>[${escapeHtml(formatPrice(node.minPrice))} - ${escapeHtml(formatPrice(node.maxPrice))}]</span>
            </div>
            <div class="tree-node-actions">
                ${addMenu}
                ${removeFromParentButton}
                <button type="button" class="deleteProductBtn" data-product-code="${escapeHtml(node.code)}">-* ELIMINA PRODOTTO</button>
            </div>
            ${isComposite ? `<ul>${children}</ul>` : `<ul>${simpleSkus}</ul>`}
        </li>
    `;
}

function renderDraftNode(node, parentCode) {
    const skuRows = node.type === "SIMPLE"
        ? (node.skus || []).map(sku => `
            <li>
                ${escapeHtml(sku.code)} - ${escapeHtml(sku.name)} (${escapeHtml(formatPrice(sku.price))}) ${sku.isNew ? "<em>[nuova]</em>" : ""}
                <button type="button" class="draftRemoveSkuBtn" data-product-code="${escapeHtml(node.code)}" data-sku-code="${escapeHtml(sku.code)}">- RIMUOVI</button>
            </li>
        `).join("")
        : "";

    const childrenHtml = (node.children || []).map(child => renderDraftNode(child, node.code)).join("");

    const addControls = node.type === "COMPOSITE"
        ? `
            <select class="draftAddChildType" data-parent-code="${escapeHtml(node.code)}">
                <option value="composite">sottoprodotto composto</option>
                <option value="simple">sottoprodotto semplice</option>
            </select>
            <button type="button" class="draftAddChildBtn" data-parent-code="${escapeHtml(node.code)}">+</button>
        `
        : `
            <select class="draftAddSkuType" data-product-code="${escapeHtml(node.code)}">
                <option value="existing">SKU esistente</option>
                <option value="new">Nuova SKU</option>
            </select>
            <button type="button" class="draftAddSkuBtn" data-product-code="${escapeHtml(node.code)}">+</button>
        `;

    const removeFromParentButton = parentCode
        ? `<button type="button" class="draftRemoveChildBtn" data-child-code="${escapeHtml(node.code)}">- RIMUOVI DAL PADRE</button>`
        : "";

    return `
        <li>
            <div class="tree-node-header">
                <strong>${escapeHtml(node.code)}</strong> -
                ${escapeHtml(node.name)} (${escapeHtml(node.type)})
                ${node.description ? `- ${escapeHtml(node.description)}` : ""}
                [${escapeHtml(formatPrice(node.minPrice))} - ${escapeHtml(formatPrice(node.maxPrice))}]
            </div>
            <div class="tree-node-actions">
                <button type="button" class="draftEditAttributesBtn" data-product-code="${escapeHtml(node.code)}">Modifica attributi</button>
                ${addControls}
                ${removeFromParentButton}
            </div>
            ${node.type === "COMPOSITE" ? `<ul>${childrenHtml}</ul>` : `<ul>${skuRows}</ul>`}
        </li>
    `;
}

function renderCompositeDraftPanel() {
    const undoDisabled = draftUndoStack.length === 0 ? "disabled" : "";
    const redoDisabled = draftRedoStack.length === 0 ? "disabled" : "";

    return `
        <div class="detail-card">
            <p><strong>Editor prodotto composto lato client (bozza)</strong></p>
            <div class="tree-node-actions">
                <button type="button" id="draftUndoBtn" ${undoDisabled}>UNDO</button>
                <button type="button" id="draftRedoBtn" ${redoDisabled}>REDO</button>
                <button type="button" id="draftSaveBtn">SALVA PRODOTTO</button>
                <button type="button" id="draftCancelBtn">ANNULLA BOZZA</button>
            </div>
            <ul class="tree-list">${renderDraftNode(compositeDraft.tree, null)}</ul>
        </div>
    `;
}

function renderDetailPanel() {
    if (compositeDraft) {
        return renderCompositeDraftPanel();
    }

    if (!selectedDetail) {
        return `<p>Seleziona un risultato dalla tabella per vedere attributi e associazioni.</p>`;
    }

    if (selectedDetail.kind === "sku") {
        const sku = selectedDetail.sku;
        return `
            <div class="detail-card">
                <p><strong>Code:</strong> ${escapeHtml(sku.code)}</p>
                <p><strong>Name:</strong> <span class="editable-sku" data-field="skuName">${escapeHtml(sku.name)}</span></p>
                <p><strong>Photo:</strong> <span class="editable-sku" data-field="skuPhoto">${escapeHtml(sku.photo || "") || "-"}</span></p>
                <p><strong>Technical description:</strong> <span class="editable-sku" data-field="skuTechnicalDescription">${escapeHtml(sku.technicalDescription || "") || "-"}</span></p>
                <p><strong>Price:</strong> <span class="editable-sku" data-field="skuPrice">${escapeHtml(formatPrice(sku.price))}</span></p>
                <p><strong>Prodotti semplici associati:</strong> ${escapeHtml((selectedDetail.linkedSimpleProductCodes || []).join(", ") || "-")}</p>
                <div class="tree-node-actions">
                    <button type="button" id="deleteSelectedSkuBtn">-* ELIMINA SKU</button>
                </div>
            </div>
        `;
    }

    if (selectedDetail.kind === "product" && selectedDetail.product) {
        return `
            <div class="detail-card">
                <p class="small-note">Per usare UNDO/REDO, crea/modifica il prodotto composto tramite la bozza lato client.</p>
                <ul class="tree-list">${renderProductNode(selectedDetail.product, null)}</ul>
                <div class="tree-node-actions">
                    <button type="button" id="saveProductEditsBtn">SALVA PRODOTTO</button>
                </div>
            </div>
        `;
    }

    return "<p>Nessun dettaglio disponibile.</p>";
}

function render() {
    if (!currentDashboard) {
        app.innerHTML = `<p class="message message--error">Home fornitore non disponibile.</p>`;
        return;
    }

    const productsPaged = paginate(currentDashboard.products || [], currentProductsPage);
    currentProductsPage = productsPaged.page;
    const productsRows = productsPaged.items.map(p => `
        <tr>
            <td><a href="#" class="detailLink" data-kind="product" data-code="${escapeHtml(p.code)}">${escapeHtml(p.code)}</a></td>
            <td>${escapeHtml(p.name)}</td>
            <td>${escapeHtml(p.type)}</td>
            <td>${escapeHtml(p.parentCode || "-")}</td>
            <td>${escapeHtml((p.childCodes || []).join(", ") || "-")}</td>
            <td>${escapeHtml((p.skuCodes || []).join(", ") || "-")}</td>
            <td>${escapeHtml(formatPrice(p.minPrice))}</td>
            <td>${escapeHtml(formatPrice(p.maxPrice))}</td>
        </tr>
    `).join("");

    const skusPaged = paginate(currentDashboard.skus || [], currentSkusPage);
    currentSkusPage = skusPaged.page;
    const skuRows = skusPaged.items.map(s => `
        <tr>
            <td><a href="#" class="detailLink" data-kind="sku" data-code="${escapeHtml(s.code)}">${escapeHtml(s.code)}</a></td>
            <td>${escapeHtml(s.name)}</td>
            <td>${escapeHtml(formatPrice(s.price))}</td>
            <td>${escapeHtml(s.photo || "-")}</td>
        </tr>
    `).join("");

    const detailPanel = renderDetailPanel();
    const simpleSkuChoices = currentDashboard.simpleSkuChoices || [];

    app.innerHTML = `
        <div id="message"></div>
        <div class="js-page-layout supplier-layout">
            <div class="layout-main">
                <section class="card search-card">
                    <form id="searchForm" class="compact-form search-form">
                        <label for="searchQ">Ricerca prodotti/SKU (nome e descrizione)</label>
                        <div class="form-inline">
                            <input id="searchQ" name="q" value="${escapeHtml(currentSearchQuery)}" required>
                            <button type="submit">RICERCA</button>
                            <button type="button" id="clearSearchBtn">Reset</button>
                        </div>
                    </form>
                </section>

                <section class="card panel-card">
                    <h2>Risultati prodotti</h2>
                    <div class="table-summary-line">
                        <p class="small-note">Visualizzati ${escapeHtml(String(productsPaged.items.length))} su ${escapeHtml(String(productsPaged.total))} prodotti (pagina ${escapeHtml(String(productsPaged.page))}).</p>
                        <div class="pager-inline">
                            ${(productsPaged.hasPreviousPage ? '<button type="button" id="prevProductsPageBtn" class="pager-btn">PRECEDENTI</button>' : "")}
                            ${(productsPaged.hasNextPage ? '<button type="button" id="nextProductsPageBtn" class="pager-btn">SUCCESSIVI</button>' : "")}
                        </div>
                    </div>
                    <div class="table-scroll">
                        <table>
                            <thead><tr><th>Code</th><th>Name</th><th>Type</th><th>Parent</th><th>Children</th><th>SKU links</th><th>Min price</th><th>Max price</th></tr></thead>
                            <tbody>${productsRows}</tbody>
                        </table>
                    </div>
                </section>

                <section class="card panel-card">
                    <h2>Risultati SKU</h2>
                    <div class="table-summary-line">
                        <p class="small-note">Visualizzate ${escapeHtml(String(skusPaged.items.length))} su ${escapeHtml(String(skusPaged.total))} SKU (pagina ${escapeHtml(String(skusPaged.page))}).</p>
                        <div class="pager-inline">
                            ${(skusPaged.hasPreviousPage ? '<button type="button" id="prevSkusPageBtn" class="pager-btn">PRECEDENTI</button>' : "")}
                            ${(skusPaged.hasNextPage ? '<button type="button" id="nextSkusPageBtn" class="pager-btn">SUCCESSIVI</button>' : "")}
                        </div>
                    </div>
                    <div class="table-scroll">
                        <table>
                            <thead><tr><th>Code</th><th>Name</th><th>Price</th><th>Photo</th></tr></thead>
                            <tbody>${skuRows}</tbody>
                        </table>
                    </div>
                </section>
            </div>

            <aside class="layout-side sticky-stack">
                <section class="card panel-card">
                    <h2>Dettaglio selezionato</h2>
                    ${detailPanel}
                </section>

                <section class="card panel-card">
                    <h2>Azioni Supplier</h2>
                    <div class="action-grid supplier-actions-stack">
                        <section class="card action-card">
                            <h3>Crea SKU</h3>
                            <form id="createSkuForm" class="compact-form action-form">
                                <label>Code <input name="skuCode" pattern="[0-9]+" title="Inserisci un codice intero" required></label>
                                <label>Name <input name="skuName" required></label>
                                <label>Price <input name="skuPrice" type="number" min="0" step="0.01" required></label>
                                <label>Photo URL <input name="skuPhoto"></label>
                                <label>Technical description <textarea name="skuTechnicalDescription" rows="3"></textarea></label>
                                <button type="submit">Salva SKU</button>
                            </form>
                        </section>

                        <section class="card action-card">
                            <h3>Crea prodotto semplice</h3>
                            <form id="createSimpleProductForm" class="compact-form action-form">
                                <label>Code <input name="productCode" pattern="[0-9]+" title="Inserisci un codice intero" required></label>
                                <label>Name <input name="productName" required></label>
                                <label>Description <textarea name="productDescription" rows="3"></textarea></label>
                                <fieldset>
                                    <legend>SKU (codice decrescente)</legend>
                                    ${simpleSkuChoices.map(s => `
                                        <label class="checkbox-row">
                                            <input type="checkbox" name="initialSkuCodes" value="${escapeHtml(s.code)}">
                                            <span>${escapeHtml(s.code)} - ${escapeHtml(s.name)} (${escapeHtml(formatPrice(s.price))})</span>
                                        </label>
                                    `).join("")}
                                </fieldset>
                                <button type="submit">Salva prodotto semplice</button>
                            </form>
                        </section>

                        <section class="card action-card">
                            <h3>Crea prodotto composto</h3>
                            <form id="createCompositeForm" class="compact-form action-form">
                                <label>Code <input name="productCode" pattern="[0-9]+" title="Inserisci un codice intero" required></label>
                                <label>Name <input name="productName" required></label>
                                <label>Description <textarea name="productDescription" rows="3"></textarea></label>
                                <button type="submit">Inizia bozza prodotto composto</button>
                            </form>
                        </section>
                    </div>
                </section>
            </aside>
        </div>
    `;

    hookActions();
}

function formToPayload(form) {
    const payload = {};
    const formData = new FormData(form);
    for (const [key, value] of formData.entries()) {
        if (payload[key] === undefined) {
            payload[key] = value;
        } else if (Array.isArray(payload[key])) {
            payload[key].push(value);
        } else {
            payload[key] = [payload[key], value];
        }
    }
    return payload;
}

function validatePayload(payload, messageTarget) {
    if (payload.skuPrice !== undefined && Number(payload.skuPrice) < 0) {
        mountMessage(messageTarget, "Il prezzo deve essere >= 0", true);
        return false;
    }
    return true;
}

async function runAction(callback, successText) {
    const message = document.getElementById("message");
    try {
        await callback();
        mountMessage(message, successText, false);
        await bootstrap();
    } catch (error) {
        mountMessage(message, error.message || "Operazione fallita", true);
    }
}

async function selectDetail(kind, code) {
    selectedEntity = { kind, code };
    selectedDetail = await loadDetail(kind, code);
}

async function saveCompositeDraft() {
    if (!compositeDraft?.tree) {
        throw new Error("Nessuna bozza da salvare");
    }

    const draftTree = deepClone(compositeDraft.tree);
    validateDraftForSave(draftTree);

    const allNodes = collectDraftNodes(draftTree);
    const newSkusByCode = new Map();
    for (const node of allNodes) {
        if (node.type !== "SIMPLE") {
            continue;
        }
        for (const sku of node.skus || []) {
            if (sku.isNew) {
                newSkusByCode.set(sku.code, sku);
            }
        }
    }

    for (const sku of newSkusByCode.values()) {
        await createSku({
            skuCode: sku.code,
            skuName: sku.name,
            skuPrice: String(sku.price),
            skuPhoto: sku.photo || "",
            skuTechnicalDescription: sku.technicalDescription || ""
        });
    }

    for (const node of allNodes) {
        if (node.type === "COMPOSITE") {
            await createCompositeProduct({
                productCode: node.code,
                productName: node.name,
                productDescription: node.description || ""
            });
        } else {
            const skuCodes = uniqueValues((node.skus || []).map(s => s.code));
            await createSimpleProduct({
                productCode: node.code,
                productName: node.name,
                productDescription: node.description || "",
                initialSkuCodes: skuCodes
            });
        }
    }

    for (const link of collectDraftLinks(draftTree)) {
        await addChild({
            parentProductCode: link.parentCode,
            childProductCode: link.childCode
        });
    }

    const rootCode = draftTree.code;
    compositeDraft = null;
    draftUndoStack = [];
    draftRedoStack = [];

    await bootstrap();
    await selectDetail("product", rootCode);
    render();
    mountMessage(document.getElementById("message"), "Prodotto composto salvato nel database");
}

function hookDraftInteractions() {
    if (!compositeDraft) {
        return;
    }

    const undoBtn = document.getElementById("draftUndoBtn");
    if (undoBtn) {
        undoBtn.addEventListener("click", undoDraft);
    }
    const redoBtn = document.getElementById("draftRedoBtn");
    if (redoBtn) {
        redoBtn.addEventListener("click", redoDraft);
    }
    const cancelBtn = document.getElementById("draftCancelBtn");
    if (cancelBtn) {
        cancelBtn.addEventListener("click", cancelDraft);
    }
    const saveBtn = document.getElementById("draftSaveBtn");
    if (saveBtn) {
        saveBtn.addEventListener("click", async () => {
            try {
                await saveCompositeDraft();
            } catch (error) {
                mountMessage(document.getElementById("message"), error.message || "Salvataggio bozza fallito", true);
            }
        });
    }

    document.querySelectorAll(".draftEditAttributesBtn").forEach(btn => {
        btn.addEventListener("click", async () => {
            const code = btn.dataset.productCode;
            const hit = findDraftNodeAndParent(code);
            if (!hit) {
                return;
            }

            const values = await openFormDialog({
                title: `Modifica attributi prodotto ${code}`,
                submitLabel: "Salva attributi",
                fields: [
                    { name: "name", label: "Name", value: hit.node.name || "", required: true },
                    { name: "description", label: "Description", value: hit.node.description || "", type: "textarea", rows: 3 }
                ]
            });
            if (!values) {
                return;
            }

            applyDraftMutation(`Attributi aggiornati per ${code}`, draft => {
                const found = findDraftNodeAndParent(code, draft.tree);
                if (!found) {
                    return false;
                }
                const cleanName = String(values.name || "").trim();
                if (!cleanName) {
                    throw new Error("Il nome prodotto non puo essere vuoto");
                }
                found.node.name = cleanName;
                found.node.description = String(values.description || "").trim();
                return true;
            });
        });
    });

    document.querySelectorAll(".draftAddChildBtn").forEach(btn => {
        btn.addEventListener("click", async () => {
            const parentCode = btn.dataset.parentCode;
            const parentDepth = nodeDepth(parentCode);
            if (parentDepth < 1) {
                return;
            }
            if (parentDepth >= 4) {
                mountMessage(document.getElementById("message"), "Profondita massima raggiunta (4 livelli)", true);
                return;
            }

            const select = document.querySelector(`.draftAddChildType[data-parent-code="${CSS.escape(parentCode)}"]`);
            const childType = select ? select.value : "composite";

            try {
                if (childType === "simple") {
                    const values = await openFormDialog({
                        title: `Nuovo sottoprodotto semplice (padre ${parentCode})`,
                        submitLabel: "Aggiungi",
                        fields: [
                            { name: "code", label: "Code", required: true, pattern: "[0-9]+", title: "Inserisci un codice intero" },
                            { name: "name", label: "Name", required: true },
                            { name: "description", label: "Description", type: "textarea", rows: 3 },
                            {
                                name: "skuCodes",
                                label: "SKU esistenti (multi-selezione)",
                                type: "multiselect",
                                options: toSortedSkuOptionsFromMap(buildKnownSkuMap()),
                                size: 8
                            }
                        ]
                    });
                    if (!values) {
                        return;
                    }

                    const code = String(values.code || "").trim();
                    const name = String(values.name || "").trim();
                    const description = String(values.description || "").trim();
                    if (!code || !name) {
                        throw new Error("Code e Name sono obbligatori per il sottoprodotto semplice");
                    }
                    if (!isIntegerCode(code)) {
                        throw new Error("Il code del prodotto deve essere un intero");
                    }
                    if (hasDraftCode(code) || existingProductCodeSet().has(code)) {
                        throw new Error(`Codice prodotto ${code} gia utilizzato`);
                    }

                    const skuCodes = uniqueValues(Array.isArray(values.skuCodes) ? values.skuCodes : []);
                    if (skuCodes.length === 0) {
                        throw new Error("Un prodotto semplice deve avere almeno una SKU");
                    }
                    const knownSkus = buildKnownSkuMap();
                    const selectedSkus = skuCodes.map(skuCode => {
                        const sku = knownSkus.get(skuCode);
                        if (!sku) {
                            throw new Error(`SKU non trovata: ${skuCode}`);
                        }
                        return normalizeDraftSku(sku);
                    });

                    applyDraftMutation(`Creato sottoprodotto semplice ${code}`, draft => {
                        const found = findDraftNodeAndParent(parentCode, draft.tree);
                        if (!found || found.node.type !== "COMPOSITE") {
                            return false;
                        }
                        found.node.children.push(normalizeDraftNode({
                            code,
                            name,
                            description,
                            type: "SIMPLE",
                            skus: selectedSkus
                        }));
                        return true;
                    });
                    return;
                }

                const values = await openFormDialog({
                    title: `Nuovo sottoprodotto composto (padre ${parentCode})`,
                    submitLabel: "Aggiungi",
                    fields: [
                        { name: "code", label: "Code", required: true, pattern: "[0-9]+", title: "Inserisci un codice intero" },
                        { name: "name", label: "Name", required: true },
                        { name: "description", label: "Description", type: "textarea", rows: 3 }
                    ]
                });
                if (!values) {
                    return;
                }
                const code = String(values.code || "").trim();
                const name = String(values.name || "").trim();
                const description = String(values.description || "").trim();
                if (!code || !name) {
                    throw new Error("Code e Name sono obbligatori per il sottoprodotto composto");
                }
                if (!isIntegerCode(code)) {
                    throw new Error("Il code del prodotto deve essere un intero");
                }
                if (hasDraftCode(code) || existingProductCodeSet().has(code)) {
                    throw new Error(`Codice prodotto ${code} gia utilizzato`);
                }

                applyDraftMutation(`Creato sottoprodotto composto ${code}`, draft => {
                    const found = findDraftNodeAndParent(parentCode, draft.tree);
                    if (!found || found.node.type !== "COMPOSITE") {
                        return false;
                    }
                    found.node.children.push(normalizeDraftNode({
                        code,
                        name,
                        description,
                        type: "COMPOSITE",
                        children: []
                    }));
                    return true;
                });
            } catch (error) {
                mountMessage(document.getElementById("message"), error.message || "Errore creazione sottoprodotto", true);
            }
        });
    });

    document.querySelectorAll(".draftRemoveChildBtn").forEach(btn => {
        btn.addEventListener("click", () => {
            const childCode = btn.dataset.childCode;
            applyDraftMutation(`Rimossa associazione padre-figlio per ${childCode}`, draft => {
                const found = findDraftNodeAndParent(childCode, draft.tree);
                if (!found || !found.parent) {
                    return false;
                }
                found.parent.children = (found.parent.children || []).filter(child => child.code !== childCode);
                return true;
            });
        });
    });

    document.querySelectorAll(".draftAddSkuBtn").forEach(btn => {
        btn.addEventListener("click", async () => {
            const productCode = btn.dataset.productCode;
            const select = document.querySelector(`.draftAddSkuType[data-product-code="${CSS.escape(productCode)}"]`);
            const mode = select ? select.value : "existing";

            try {
                if (mode === "new") {
                    const values = await openFormDialog({
                        title: `Nuova SKU per prodotto ${productCode}`,
                        submitLabel: "Aggiungi SKU",
                        fields: [
                            { name: "skuCode", label: "Code", required: true, pattern: "[0-9]+", title: "Inserisci un codice intero" },
                            { name: "skuName", label: "Name", required: true },
                            { name: "skuPrice", label: "Price", type: "number", min: "0", step: "0.01", required: true },
                            { name: "skuPhoto", label: "Photo URL" },
                            { name: "skuTechnicalDescription", label: "Technical description", type: "textarea", rows: 3 }
                        ]
                    });
                    if (!values) {
                        return;
                    }
                    const skuCode = String(values.skuCode || "").trim();
                    const skuName = String(values.skuName || "").trim();
                    const skuPrice = String(values.skuPrice || "").trim();
                    const skuPhoto = String(values.skuPhoto || "").trim();
                    const skuTechnicalDescription = String(values.skuTechnicalDescription || "").trim();
                    if (!skuCode || !skuName || !skuPrice) {
                        throw new Error("Code, Name e Price della SKU sono obbligatori");
                    }
                    if (!isIntegerCode(skuCode)) {
                        throw new Error("Il code della SKU deve essere un intero");
                    }
                    if (toNumber(skuPrice, -1) < 0) {
                        throw new Error("Il prezzo della SKU deve essere >= 0");
                    }
                    if (buildKnownSkuMap().has(skuCode)) {
                        throw new Error(`Codice SKU ${skuCode} gia utilizzato`);
                    }

                    applyDraftMutation(`Aggiunta nuova SKU ${skuCode} al prodotto ${productCode}`, draft => {
                        const found = findDraftNodeAndParent(productCode, draft.tree);
                        if (!found || found.node.type !== "SIMPLE") {
                            return false;
                        }
                        found.node.skus.push(normalizeDraftSku({
                            code: skuCode,
                            name: skuName,
                            price: toNumber(skuPrice, 0),
                            photo: skuPhoto,
                            technicalDescription: skuTechnicalDescription,
                            isNew: true
                        }));
                        return true;
                    });
                    return;
                }

                const values = await openFormDialog({
                    title: `Associa SKU esistenti a ${productCode}`,
                    submitLabel: "Associa SKU",
                    fields: [
                        {
                            name: "skuCodes",
                            label: "SKU esistenti (multi-selezione)",
                            type: "multiselect",
                            options: toSortedSkuOptionsFromMap(buildKnownSkuMap()),
                            size: 8
                        }
                    ]
                });
                if (!values) {
                    return;
                }
                const skuCodes = uniqueValues(Array.isArray(values.skuCodes) ? values.skuCodes : []);
                if (skuCodes.length === 0) {
                    throw new Error("Nessuna SKU selezionata");
                }
                const knownSkus = buildKnownSkuMap();

                applyDraftMutation(`Aggiornata scelta SKU per ${productCode}`, draft => {
                    const found = findDraftNodeAndParent(productCode, draft.tree);
                    if (!found || found.node.type !== "SIMPLE") {
                        return false;
                    }
                    const existingCodes = new Set((found.node.skus || []).map(s => s.code));
                    for (const skuCode of skuCodes) {
                        const sku = knownSkus.get(skuCode);
                        if (!sku) {
                            throw new Error(`SKU non trovata: ${skuCode}`);
                        }
                        if (!existingCodes.has(skuCode)) {
                            found.node.skus.push(normalizeDraftSku(sku));
                            existingCodes.add(skuCode);
                        }
                    }
                    return true;
                });
            } catch (error) {
                mountMessage(document.getElementById("message"), error.message || "Errore scelta SKU", true);
            }
        });
    });

    document.querySelectorAll(".draftRemoveSkuBtn").forEach(btn => {
        btn.addEventListener("click", () => {
            const productCode = btn.dataset.productCode;
            const skuCode = btn.dataset.skuCode;
            applyDraftMutation(`Rimossa associazione SKU ${skuCode} da ${productCode}`, draft => {
                const found = findDraftNodeAndParent(productCode, draft.tree);
                if (!found || found.node.type !== "SIMPLE") {
                    return false;
                }
                found.node.skus = (found.node.skus || []).filter(s => s.code !== skuCode);
                return true;
            });
        });
    });
}

function hookActions() {
    const searchForm = document.getElementById("searchForm");
    if (searchForm) {
        searchForm.addEventListener("submit", async event => {
            event.preventDefault();
            const formData = new FormData(event.currentTarget);
            currentSearchQuery = String(formData.get("q") || "").trim();
            currentProductsPage = 1;
            currentSkusPage = 1;
            await bootstrap();
        });
    }

    const clearSearchBtn = document.getElementById("clearSearchBtn");
    if (clearSearchBtn) {
        clearSearchBtn.addEventListener("click", async () => {
            currentSearchQuery = "";
            currentProductsPage = 1;
            currentSkusPage = 1;
            selectedEntity = null;
            selectedDetail = null;
            pendingProductEdits.clear();
            await bootstrap();
        });
    }

    document.querySelectorAll(".detailLink").forEach(link => {
        link.addEventListener("click", async event => {
            event.preventDefault();
            const { kind, code } = event.currentTarget.dataset;
            await runAction(async () => {
                await selectDetail(kind, code);
                render();
            }, `Dettaglio caricato: ${code}`);
        });
    });

    const prevProductsPageBtn = document.getElementById("prevProductsPageBtn");
    if (prevProductsPageBtn) {
        prevProductsPageBtn.addEventListener("click", () => {
            currentProductsPage = Math.max(1, currentProductsPage - 1);
            render();
        });
    }
    const nextProductsPageBtn = document.getElementById("nextProductsPageBtn");
    if (nextProductsPageBtn) {
        nextProductsPageBtn.addEventListener("click", () => {
            currentProductsPage += 1;
            render();
        });
    }
    const prevSkusPageBtn = document.getElementById("prevSkusPageBtn");
    if (prevSkusPageBtn) {
        prevSkusPageBtn.addEventListener("click", () => {
            currentSkusPage = Math.max(1, currentSkusPage - 1);
            render();
        });
    }
    const nextSkusPageBtn = document.getElementById("nextSkusPageBtn");
    if (nextSkusPageBtn) {
        nextSkusPageBtn.addEventListener("click", () => {
            currentSkusPage += 1;
            render();
        });
    }

    const createSkuForm = document.getElementById("createSkuForm");
    if (createSkuForm) {
        createSkuForm.addEventListener("submit", async event => {
            event.preventDefault();
            const payload = formToPayload(event.currentTarget);
            if (!validatePayload(payload, document.getElementById("message"))) {
                return;
            }
            await runAction(async () => {
                await createSku(payload);
                await selectDetail("sku", payload.skuCode);
            }, "SKU salvata");
        });
    }

    const createSimpleProductForm = document.getElementById("createSimpleProductForm");
    if (createSimpleProductForm) {
        createSimpleProductForm.addEventListener("submit", async event => {
            event.preventDefault();
            const payload = formToPayload(event.currentTarget);
            if (!Array.isArray(payload.initialSkuCodes) && !payload.initialSkuCodes) {
                mountMessage(document.getElementById("message"), "Seleziona almeno una SKU", true);
                return;
            }
            await runAction(async () => {
                await createSimpleProduct(payload);
                await selectDetail("product", payload.productCode);
            }, "Prodotto semplice salvato");
        });
    }

    const createCompositeForm = document.getElementById("createCompositeForm");
    if (createCompositeForm) {
        createCompositeForm.addEventListener("submit", event => {
            event.preventDefault();
            const payload = formToPayload(event.currentTarget);
            try {
                beginCompositeDraftFromForm(payload);
                selectedEntity = null;
                selectedDetail = null;
                render();
                mountMessage(document.getElementById("message"), "Bozza prodotto composto creata (UNDO/REDO attivi)");
            } catch (error) {
                mountMessage(document.getElementById("message"), error.message || "Creazione bozza fallita", true);
            }
        });
    }

    hookDetailInteractions();
    hookDraftInteractions();
}

function findProductInDetail(node, code) {
    if (!node) {
        return null;
    }
    if (node.code === code) {
        return node;
    }
    for (const child of node.children || []) {
        const found = findProductInDetail(child, code);
        if (found) {
            return found;
        }
    }
    return null;
}

function hookDetailInteractions() {
    const message = document.getElementById("message");
    if (compositeDraft) {
        return;
    }

    document.querySelectorAll(".editable-sku").forEach(el => {
        el.addEventListener("click", () => {
            if (el.dataset.editing === "1" || !selectedDetail || selectedDetail.kind !== "sku") {
                return;
            }
            el.dataset.editing = "1";
            const field = el.dataset.field;
            const currentValue = field === "skuPrice"
                ? String(selectedDetail.sku.price ?? "")
                : String(selectedDetail.sku[field === "skuTechnicalDescription" ? "technicalDescription" : field.replace("sku", "").replace(/^./, c => c.toLowerCase())] ?? "");
            const input = document.createElement("input");
            input.value = currentValue;
            input.addEventListener("blur", async () => {
                const nextValue = input.value.trim();
                const sku = selectedDetail.sku;
                const payload = {
                    skuCode: sku.code,
                    skuName: field === "skuName" ? nextValue : sku.name,
                    skuPhoto: field === "skuPhoto" ? nextValue : (sku.photo || ""),
                    skuTechnicalDescription: field === "skuTechnicalDescription" ? nextValue : (sku.technicalDescription || ""),
                    skuPrice: field === "skuPrice" ? nextValue : sku.price
                };
                await runAction(async () => {
                    await updateSku(payload);
                    await selectDetail("sku", sku.code);
                }, "SKU aggiornata");
            });
            el.innerHTML = "";
            el.appendChild(input);
            input.focus();
        });
    });

    document.querySelectorAll(".editable-product").forEach(el => {
        el.addEventListener("click", () => {
            if (el.dataset.editing === "1") {
                return;
            }
            el.dataset.editing = "1";
            const code = el.dataset.code;
            const field = el.dataset.field;
            const key = `${code}:${field}`;
            const input = document.createElement("input");
            input.value = pendingProductEdits.has(key) ? pendingProductEdits.get(key) : el.textContent.trim();
            input.addEventListener("blur", () => {
                pendingProductEdits.set(key, input.value.trim());
                render();
            });
            el.innerHTML = "";
            el.appendChild(input);
            input.focus();
        });
    });

    const saveProductEditsBtn = document.getElementById("saveProductEditsBtn");
    if (saveProductEditsBtn) {
        saveProductEditsBtn.addEventListener("click", async () => {
            if (pendingProductEdits.size === 0) {
                mountMessage(message, "Nessuna modifica prodotto da salvare", false);
                return;
            }
            await runAction(async () => {
                const grouped = new Map();
                for (const [key, value] of pendingProductEdits.entries()) {
                    const [code, field] = key.split(":");
                    if (!grouped.has(code)) {
                        grouped.set(code, { productCode: code });
                    }
                    grouped.get(code)[field] = value;
                }
                for (const payload of grouped.values()) {
                    const fallback = findProductInDetail(selectedDetail?.product, payload.productCode);
                    await updateProduct({
                        productCode: payload.productCode,
                        productName: payload.productName ?? fallback?.name ?? "",
                        productDescription: payload.productDescription ?? fallback?.description ?? ""
                    });
                }
                pendingProductEdits.clear();
                if (selectedEntity) {
                    await selectDetail(selectedEntity.kind, selectedEntity.code);
                }
            }, "Prodotto aggiornato");
        });
    }

    const deleteSelectedSkuBtn = document.getElementById("deleteSelectedSkuBtn");
    if (deleteSelectedSkuBtn && selectedDetail?.kind === "sku") {
        deleteSelectedSkuBtn.addEventListener("click", async () => {
            const skuCode = selectedDetail.sku.code;
            await runAction(async () => {
                await deleteSku(skuCode);
                selectedDetail = null;
                selectedEntity = null;
            }, "SKU eliminata");
        });
    }

    document.querySelectorAll(".removeChildBtn").forEach(btn => {
        btn.addEventListener("click", async () => {
            await runAction(async () => {
                await removeChild({ childProductCode: btn.dataset.childCode });
                if (selectedEntity) {
                    await selectDetail(selectedEntity.kind, selectedEntity.code);
                }
            }, "Relazione padre-figlio rimossa");
        });
    });

    document.querySelectorAll(".deleteProductBtn").forEach(btn => {
        btn.addEventListener("click", async () => {
            await runAction(async () => {
                await deleteProduct(btn.dataset.productCode);
                selectedDetail = null;
                selectedEntity = null;
            }, "Prodotto eliminato");
        });
    });

    document.querySelectorAll(".unlinkSkuBtn").forEach(btn => {
        btn.addEventListener("click", async () => {
            await runAction(async () => {
                await removeSkuLink({
                    productCode: btn.dataset.productCode,
                    skuCode: btn.dataset.skuCode
                });
                if (selectedEntity) {
                    await selectDetail(selectedEntity.kind, selectedEntity.code);
                }
            }, "Associazione SKU rimossa");
        });
    });

    document.querySelectorAll(".deleteSkuBtn").forEach(btn => {
        btn.addEventListener("click", async () => {
            await runAction(async () => {
                await deleteSku(btn.dataset.skuCode);
                if (selectedEntity) {
                    await selectDetail(selectedEntity.kind, selectedEntity.code);
                }
            }, "SKU eliminata");
        });
    });

    document.querySelectorAll(".addChildBtn").forEach(btn => {
        btn.addEventListener("click", async () => {
            const parentCode = btn.dataset.parentCode;
            const select = document.querySelector(`.addChildType[data-parent-code="${CSS.escape(parentCode)}"]`);
            const childType = select ? select.value : "composite";
            await runAction(async () => {
                if (childType === "simple") {
                    const values = await openFormDialog({
                        title: `Nuovo sottoprodotto semplice (padre ${parentCode})`,
                        submitLabel: "Crea e associa",
                        fields: [
                            { name: "productCode", label: "Code", required: true, pattern: "[0-9]+", title: "Inserisci un codice intero" },
                            { name: "productName", label: "Name", required: true },
                            { name: "productDescription", label: "Description", type: "textarea", rows: 3 },
                            {
                                name: "skuCodes",
                                label: "SKU esistenti (multi-selezione)",
                                type: "multiselect",
                                options: toSortedSkuOptionsFromDashboard(),
                                size: 8
                            }
                        ]
                    });
                    if (!values) {
                        return;
                    }
                    const productCode = String(values.productCode || "").trim();
                    const productName = String(values.productName || "").trim();
                    const productDescription = String(values.productDescription || "").trim();
                    const skuCodes = uniqueValues(Array.isArray(values.skuCodes) ? values.skuCodes : []);

                    if (!productCode || !productName || skuCodes.length === 0) {
                        throw new Error("Dati mancanti per il sottoprodotto semplice");
                    }
                    if (!isIntegerCode(productCode)) {
                        throw new Error("Il code del prodotto deve essere un intero");
                    }
                    await createSimpleProduct({ productCode, productName, productDescription, initialSkuCodes: skuCodes });
                    await addChild({ parentProductCode: parentCode, childProductCode: productCode });
                } else {
                    const values = await openFormDialog({
                        title: `Nuovo sottoprodotto composto (padre ${parentCode})`,
                        submitLabel: "Crea e associa",
                        fields: [
                            { name: "productCode", label: "Code", required: true, pattern: "[0-9]+", title: "Inserisci un codice intero" },
                            { name: "productName", label: "Name", required: true },
                            { name: "productDescription", label: "Description", type: "textarea", rows: 3 }
                        ]
                    });
                    if (!values) {
                        return;
                    }
                    const productCode = String(values.productCode || "").trim();
                    const productName = String(values.productName || "").trim();
                    const productDescription = String(values.productDescription || "").trim();
                    if (!productCode || !productName) {
                        throw new Error("Dati mancanti per il sottoprodotto composto");
                    }
                    if (!isIntegerCode(productCode)) {
                        throw new Error("Il code del prodotto deve essere un intero");
                    }
                    await createCompositeProduct({ productCode, productName, productDescription });
                    await addChild({ parentProductCode: parentCode, childProductCode: productCode });
                }
                if (selectedEntity) {
                    await selectDetail(selectedEntity.kind, selectedEntity.code);
                }
            }, "Sottoprodotto aggiunto");
        });
    });

    document.querySelectorAll(".addSkuBtn").forEach(btn => {
        btn.addEventListener("click", async () => {
            const productCode = btn.dataset.productCode;
            const select = document.querySelector(`.addSkuType[data-product-code="${CSS.escape(productCode)}"]`);
            const mode = select ? select.value : "existing";
            await runAction(async () => {
                if (mode === "new") {
                    const values = await openFormDialog({
                        title: `Nuova SKU per prodotto ${productCode}`,
                        submitLabel: "Crea e associa",
                        fields: [
                            { name: "skuCode", label: "Code", required: true, pattern: "[0-9]+", title: "Inserisci un codice intero" },
                            { name: "skuName", label: "Name", required: true },
                            { name: "skuPrice", label: "Price", type: "number", min: "0", step: "0.01", required: true },
                            { name: "skuPhoto", label: "Photo URL" },
                            { name: "skuTechnicalDescription", label: "Technical description", type: "textarea", rows: 3 }
                        ]
                    });
                    if (!values) {
                        return;
                    }
                    const skuCode = String(values.skuCode || "").trim();
                    const skuName = String(values.skuName || "").trim();
                    const skuPrice = String(values.skuPrice || "").trim();
                    const skuPhoto = String(values.skuPhoto || "").trim();
                    const skuTechnicalDescription = String(values.skuTechnicalDescription || "").trim();
                    if (!skuCode || !skuName || !skuPrice) {
                        throw new Error("Dati mancanti per la nuova SKU");
                    }
                    if (!isIntegerCode(skuCode)) {
                        throw new Error("Il code della SKU deve essere un intero");
                    }
                    if (toNumber(skuPrice, -1) < 0) {
                        throw new Error("Il prezzo della SKU deve essere >= 0");
                    }
                    await createSku({ skuCode, skuName, skuPrice, skuPhoto, skuTechnicalDescription });
                    await addSkuLink({ productCode, skuCode });
                } else {
                    const values = await openFormDialog({
                        title: `Associa SKU esistenti a ${productCode}`,
                        submitLabel: "Associa SKU",
                        fields: [
                            {
                                name: "skuCodes",
                                label: "SKU esistenti (multi-selezione)",
                                type: "multiselect",
                                options: toSortedSkuOptionsFromDashboard(),
                                size: 8
                            }
                        ]
                    });
                    if (!values) {
                        return;
                    }
                    const skuCodes = uniqueValues(Array.isArray(values.skuCodes) ? values.skuCodes : []);
                    if (skuCodes.length === 0) {
                        throw new Error("Nessuna SKU selezionata");
                    }
                    for (const skuCode of skuCodes) {
                        await addSkuLink({ productCode, skuCode });
                    }
                }
                if (selectedEntity) {
                    await selectDetail(selectedEntity.kind, selectedEntity.code);
                }
            }, "Associazione SKU aggiornata");
        });
    });
}

async function bootstrap() {
    currentDashboard = await loadDashboard(currentSearchQuery);
    if (selectedEntity) {
        try {
            selectedDetail = await loadDetail(selectedEntity.kind, selectedEntity.code);
        } catch {
            selectedDetail = null;
            selectedEntity = null;
        }
    }
    render();
}

bootstrap().catch(error => {
    app.innerHTML = `<p class="message message--error">${escapeHtml(error.message || String(error))}</p>`;
});
