import {
    cloneConfiguration,
    createConfiguration,
    deleteConfiguration,
    loadConfigurationDetail,
    loadDashboard,
    loadOptions,
    loadOptionsForConfiguration,
    updateConfiguration
} from "./api.js?v=20260519_4";
import { escapeHtml, formatPrice, mountMessage } from "../shared/dom.js?v=20260519_1";

const app = document.getElementById("app");
let currentPage = 1;
let currentConfigPage = 1;
const TABLE_PAGE_SIZE = 10;

function paginate(items, page, pageSize = TABLE_PAGE_SIZE) {
    const total = items.length;
    const maxPage = Math.max(1, Math.ceil(total / pageSize));
    const safePage = Math.min(Math.max(1, page), maxPage);
    const from = Math.min((safePage - 1) * pageSize, total);
    const to = Math.min(from + pageSize, total);
    return {
        page: safePage,
        total,
        pageSize,
        items: items.slice(from, to),
        hasPreviousPage: safePage > 1,
        hasNextPage: to < total
    };
}

function render(dashboard) {
    if (!dashboard || !Array.isArray(dashboard.rootProducts) || !Array.isArray(dashboard.configurations)) {
        app.innerHTML = `<p class="message message--error">Formato home cliente non valido.</p>`;
        return;
    }

    const rootRows = dashboard.rootProducts.map(r => `
        <tr>
            <td>${escapeHtml(r.code)}</td>
            <td>${escapeHtml(r.name)}</td>
            <td>${escapeHtml(r.type)}</td>
            <td>${escapeHtml(formatPrice(r.minPrice))}</td>
            <td>${escapeHtml(formatPrice(r.maxPrice))}</td>
            <td><button type="button" data-root="${escapeHtml(r.code)}" class="configureBtn">Configura</button></td>
        </tr>
    `).join("");

    const pagedConfigurations = paginate(Array.isArray(dashboard.configurations) ? dashboard.configurations : [], currentConfigPage);
    currentConfigPage = pagedConfigurations.page;
    const configRows = pagedConfigurations.items.map(c => {
        const safeItems = Array.isArray(c.items) ? c.items : [];
        const items = safeItems
            .map(i => `
                <div class="config-item">
                    ${escapeHtml(i.simpleProductCode)} -&gt; ${escapeHtml(i.selectedSkuCode)}
                    <span>(${escapeHtml(formatPrice(i.selectedPrice))})</span>
                </div>
            `)
            .join("");
        return `
            <tr>
                <td>${escapeHtml(c.id)}</td>
                <td>${escapeHtml(c.name || "")}</td>
                <td>${escapeHtml(c.rootProductCode)}</td>
                <td>${escapeHtml(c.createdAt)}</td>
                <td>${escapeHtml(c.updatedAt)}</td>
                <td><div class="config-items-list">${items}</div></td>
                <td>${escapeHtml(formatPrice(c.totalPrice))}</td>
                <td class="table-actions config-actions">
                    <div class="action-row">
                        <button type="button" data-config-id="${escapeHtml(c.id)}" class="detailCfgBtn">Dettaglio</button>
                        <button type="button" data-config-id="${escapeHtml(c.id)}" class="editCfgBtn">Modifica</button>
                    </div>
                    <button type="button" data-config-id="${escapeHtml(c.id)}" class="deleteCfgBtn">Elimina</button>
                    <form class="clone-inline-form" data-config-id="${escapeHtml(c.id)}">
                        <input type="text" name="clonedConfigurationName" maxlength="120" required value="${escapeHtml(`Copia ${c.name || "Configurazione"}`)}">
                        <button type="submit">Clona</button>
                    </form>
                </td>
            </tr>
        `;
    }).join("");

    const noRoots = dashboard.rootProducts.length === 0 ? `<p>Nessun prodotto root disponibile.</p>` : "";
    const noConfigs = pagedConfigurations.total === 0 ? `<p>Nessuna configurazione salvata.</p>` : "";

    app.innerHTML = `
        <div id="message"></div>
        <div class="js-page-layout client-layout">
            <div class="layout-main">
                <section class="card panel-card">
                    <h2>Prodotti composti di primo livello</h2>
                    <div class="table-summary-line">
                        <p class="small-note">Visualizzati ${escapeHtml(String(dashboard.rootProducts.length))} su ${escapeHtml(String(dashboard.totalRootProducts || 0))} prodotti composti di primo livello (pagina ${escapeHtml(String(dashboard.page || 1))}).</p>
                        <div class="pager-inline" id="rootPagerInline">
                            ${(dashboard.hasPreviousPage ? '<button type="button" id="prevPageBtn" class="pager-btn">PRECEDENTI</button>' : "")}
                            ${(dashboard.hasNextPage ? '<button type="button" id="nextPageBtn" class="pager-btn">SUCCESSIVI</button>' : "")}
                        </div>
                    </div>
                    ${noRoots}
                    <div class="table-scroll">
                        <table>
                            <thead><tr><th>Code</th><th>Name</th><th>Type</th><th>Min price</th><th>Max price</th><th>Action</th></tr></thead>
                            <tbody>${rootRows}</tbody>
                        </table>
                    </div>
                </section>

                <section class="card panel-card">
                    <h2>Le mie configurazioni</h2>
                    <div class="table-summary-line">
                        <p class="small-note">Visualizzate ${escapeHtml(String(pagedConfigurations.items.length))} su ${escapeHtml(String(pagedConfigurations.total))} configurazioni (pagina ${escapeHtml(String(pagedConfigurations.page))}).</p>
                        <div class="pager-inline" id="configPagerInline">
                            ${(pagedConfigurations.hasPreviousPage ? '<button type="button" id="prevConfigPageBtn" class="pager-btn">PRECEDENTI</button>' : "")}
                            ${(pagedConfigurations.hasNextPage ? '<button type="button" id="nextConfigPageBtn" class="pager-btn">SUCCESSIVI</button>' : "")}
                        </div>
                    </div>
                    ${noConfigs}
                    <div class="table-scroll configurations-table-scroll">
                        <table class="configurations-table">
                            <colgroup>
                                <col class="cfg-col-id">
                                <col class="cfg-col-name">
                                <col class="cfg-col-root">
                                <col class="cfg-col-date">
                                <col class="cfg-col-date">
                                <col class="cfg-col-items">
                                <col class="cfg-col-total">
                                <col class="cfg-col-actions">
                            </colgroup>
                            <thead><tr><th>ID</th><th>Name</th><th>Root</th><th>Created at</th><th>Updated at</th><th>Items</th><th>Total</th><th>Action</th></tr></thead>
                            <tbody>${configRows}</tbody>
                        </table>
                    </div>
                </section>
            </div>

            <aside class="layout-side sticky-stack">
                <section class="card panel-card">
                    <h2>Configuratore</h2>
                    <div id="configurator"><p class="small-note">Seleziona un prodotto o una configurazione da modificare.</p></div>
                </section>
                <section class="card panel-card">
                    <h2>Dettaglio configurazione</h2>
                    <div id="detailPanel"><p class="small-note">Apri il dettaglio da una configurazione salvata.</p></div>
                </section>
            </aside>
        </div>
    `;

    bindEvents(dashboard);
}

function bindEvents(dashboard) {
    document.querySelectorAll(".configureBtn").forEach(btn => {
        btn.addEventListener("click", async () => {
            await showConfiguratorForCreate(btn.dataset.root);
        });
    });

    document.querySelectorAll(".detailCfgBtn").forEach(btn => {
        btn.addEventListener("click", async () => {
            await showConfigurationDetail(btn.dataset.configId);
        });
    });

    document.querySelectorAll(".editCfgBtn").forEach(btn => {
        btn.addEventListener("click", async () => {
            await showConfiguratorForUpdate(btn.dataset.configId);
        });
    });

    document.querySelectorAll(".clone-inline-form").forEach(form => {
        form.addEventListener("submit", async event => {
            event.preventDefault();
            const message = document.getElementById("message");
            const target = event.currentTarget;
            const clonedName = String(new FormData(target).get("clonedConfigurationName") || "").trim();
            if (!clonedName) {
                mountMessage(message, "Inserisci un nome per la configurazione clonata", true);
                return;
            }
            try {
                const result = await cloneConfiguration({
                    sourceConfigurationId: target.dataset.configId,
                    clonedConfigurationName: clonedName
                });
                mountMessage(message, "Configurazione clonata");
                await bootstrap();
                if (result && result.configurationId) {
                    await showConfigurationDetail(result.configurationId);
                }
            } catch (error) {
                mountMessage(message, error.message, true);
            }
        });
    });

    document.querySelectorAll(".deleteCfgBtn").forEach(btn => {
        btn.addEventListener("click", async () => {
            const message = document.getElementById("message");
            try {
                await deleteConfiguration(btn.dataset.configId);
                mountMessage(message, "Configurazione eliminata");
                const total = Number(dashboard.totalRootProducts || 0);
                const lastPage = Math.max(1, Math.ceil(total / 10));
                if (currentPage > lastPage) {
                    currentPage = lastPage;
                }
                await bootstrap();
                const detailPanel = document.getElementById("detailPanel");
                if (detailPanel) {
                    detailPanel.innerHTML = "";
                }
            } catch (error) {
                mountMessage(message, error.message, true);
            }
        });
    });

    const prevPageBtn = document.getElementById("prevPageBtn");
    if (prevPageBtn) {
        prevPageBtn.addEventListener("click", async () => {
            currentPage = Math.max(1, currentPage - 1);
            await bootstrap();
        });
    }

    const nextPageBtn = document.getElementById("nextPageBtn");
    if (nextPageBtn) {
        nextPageBtn.addEventListener("click", async () => {
            currentPage += 1;
            await bootstrap();
        });
    }

    const prevConfigPageBtn = document.getElementById("prevConfigPageBtn");
    if (prevConfigPageBtn) {
        prevConfigPageBtn.addEventListener("click", () => {
            currentConfigPage = Math.max(1, currentConfigPage - 1);
            render(dashboard);
        });
    }

    const nextConfigPageBtn = document.getElementById("nextConfigPageBtn");
    if (nextConfigPageBtn) {
        nextConfigPageBtn.addEventListener("click", () => {
            currentConfigPage += 1;
            render(dashboard);
        });
    }
}

function renderTreeNode(node, selectedSkus, depth = 1) {
    const safeSelected = selectedSkus || {};
    const children = Array.isArray(node.children) ? node.children : [];
    const skus = Array.isArray(node.skus) ? node.skus : [];

    let simpleSelect = "";
    if (node.type === "SIMPLE") {
        const options = skus.map(s => {
            const selected = safeSelected[node.code] === s.code ? "selected" : "";
            return `<option value="${escapeHtml(s.code)}" ${selected}>${escapeHtml(s.code)} - ${escapeHtml(s.name)} (${escapeHtml(formatPrice(s.price))})</option>`;
        }).join("");

        const placeholderSelected = safeSelected[node.code] ? "" : "selected";
        simpleSelect = `
            <input type="hidden" name="simpleProductCode" value="${escapeHtml(node.code)}">
            <label>SKU
                <select name="sku_${escapeHtml(node.code)}" required>
                    <option value="" ${placeholderSelected}>-- Seleziona SKU --</option>
                    ${options}
                </select>
            </label>
        `;
    }

    const headerHtml = `<strong>${escapeHtml(node.code)} - ${escapeHtml(node.name)}</strong>`;
    if (node.type === "SIMPLE") {
        return `
            <li>
                <div class="tree-node-header">${headerHtml}</div>
                ${simpleSelect}
            </li>
        `;
    }

    const childrenHtml = children.length > 0
        ? `<ul class="tree-list">${children.map(child => renderTreeNode(child, safeSelected, depth + 1)).join("")}</ul>`
        : "<p class='small-note'>Nessun sottoprodotto.</p>";
    const openAttr = depth === 1 ? "open" : "";

    return `
        <li>
            <details class="tree-branch" ${openAttr}>
                <summary class="tree-node-header">${headerHtml}</summary>
                ${childrenHtml}
            </details>
        </li>
    `;
}

function renderConfigurator(container, options, mode, configurationId) {
    const selectedSkus = options.selectedSkus || {};
    const defaultName = mode === "update"
        ? (options.configurationName || "")
        : `Configurazione ${options.rootProductName || options.rootProductCode}`;

    const treeHtml = options.tree ? `<ul class="tree-list">${renderTreeNode(options.tree, selectedSkus)}</ul>` : "";

    container.innerHTML = `
        <section class="card">
            <h2>${mode === "update" ? "Modifica configurazione" : "Nuova configurazione"}</h2>
            <p>Prodotto selezionato: <strong>${escapeHtml(options.rootProductCode)} - ${escapeHtml(options.rootProductName || "")}</strong></p>
            <form id="cfgForm">
                <input type="hidden" name="rootProductCode" value="${escapeHtml(options.rootProductCode)}">
                ${mode === "update" ? `<input type="hidden" name="configurationId" value="${escapeHtml(configurationId)}">` : ""}
                <label>Nome configurazione
                    <input type="text" name="configurationName" maxlength="120" required value="${escapeHtml(defaultName)}">
                </label>
                <h3>Schema prodotto e scelta SKU</h3>
                ${treeHtml}
                <button type="submit">${mode === "update" ? "Salva modifiche" : "Salva configurazione"}</button>
            </form>
        </section>
    `;
}

function formDataToPayload(formData) {
    const payload = {};
    for (const [k, v] of formData.entries()) {
        if (payload[k] === undefined) {
            payload[k] = v;
        } else if (Array.isArray(payload[k])) {
            payload[k].push(v);
        } else {
            payload[k] = [payload[k], v];
        }
    }
    return payload;
}

async function showConfigurationDetail(configurationId) {
    const panel = document.getElementById("detailPanel");
    const message = document.getElementById("message");
    if (!panel) {
        return;
    }
    panel.innerHTML = "<p>Caricamento dettaglio configurazione...</p>";

    try {
        const detail = await loadConfigurationDetail(configurationId);
        const rows = (detail.items || []).map(item => `
            <tr>
                <td>${escapeHtml(item.simpleProductCode)} - ${escapeHtml(item.simpleProductName)}</td>
                <td>${escapeHtml(item.skuCode)} - ${escapeHtml(item.skuName)}</td>
                <td>${escapeHtml(item.technicalDescription || "-")}</td>
                <td>${escapeHtml(formatPrice(item.price))}</td>
            </tr>
        `).join("");

        panel.innerHTML = `
            <section class="card">
                <h2>Dettaglio Configurazione</h2>
                <p><strong>ID:</strong> ${escapeHtml(detail.id)}</p>
                <p><strong>Nome:</strong> ${escapeHtml(detail.name)}</p>
                <p><strong>Prodotto root:</strong> ${escapeHtml(detail.rootProductCode)}</p>
                <p><strong>Creata il:</strong> ${escapeHtml(detail.createdAt)}</p>
                <p><strong>Ultima modifica:</strong> ${escapeHtml(detail.updatedAt)}</p>
                <p><strong>Prezzo totale:</strong> ${escapeHtml(formatPrice(detail.totalPrice))}</p>
            </section>
            <h3>SKU selezionate</h3>
            <table>
                <thead><tr><th>Prodotto semplice</th><th>SKU</th><th>Descrizione tecnica</th><th>Prezzo</th></tr></thead>
                <tbody>${rows}</tbody>
            </table>
        `;
    } catch (error) {
        panel.innerHTML = "";
        mountMessage(message, error.message, true);
    }
}

async function showConfiguratorForCreate(rootProductCode) {
    const container = document.getElementById("configurator");
    const message = document.getElementById("message");
    try {
        const options = await loadOptions(rootProductCode);
        renderConfigurator(container, options, "create", null);
        const cfgForm = document.getElementById("cfgForm");
        if (cfgForm) {
            cfgForm.addEventListener("submit", async event => {
                event.preventDefault();
                try {
                    const payload = formDataToPayload(new FormData(event.currentTarget));
                    const result = await createConfiguration(payload);
                    mountMessage(message, "Configurazione creata");
                    await bootstrap();
                    container.innerHTML = "";
                    if (result && result.configurationId) {
                        await showConfigurationDetail(result.configurationId);
                    }
                } catch (error) {
                    mountMessage(message, error.message, true);
                }
            });
        }
    } catch (error) {
        mountMessage(message, error.message, true);
    }
}

async function showConfiguratorForUpdate(configurationId) {
    const container = document.getElementById("configurator");
    const message = document.getElementById("message");
    if (!configurationId) {
        mountMessage(message, "configurationId mancante per la modifica", true);
        return;
    }

    container.innerHTML = "<p>Caricamento configurazione in modifica...</p>";
    try {
        const options = await loadOptionsForConfiguration(configurationId);
        renderConfigurator(container, options, "update", configurationId);
        const cfgForm = document.getElementById("cfgForm");
        if (cfgForm) {
            cfgForm.addEventListener("submit", async event => {
                event.preventDefault();
                try {
                    const payload = formDataToPayload(new FormData(event.currentTarget));
                    payload.configurationId = String(configurationId);
                    payload.rootProductCode = options.rootProductCode;
                    await updateConfiguration(payload);
                    mountMessage(message, "Configurazione aggiornata");
                    await bootstrap();
                    container.innerHTML = "";
                    await showConfigurationDetail(configurationId);
                } catch (error) {
                    mountMessage(message, error.message, true);
                }
            });
        }
    } catch (error) {
        mountMessage(message, error.message, true);
    }
}

async function bootstrap() {
    try {
        const dashboard = await loadDashboard(currentPage);
        if (dashboard.page) {
            currentPage = dashboard.page;
        }
        render(dashboard);
    } catch (error) {
        app.innerHTML = `<p class="message message--error">${escapeHtml(error.message)}</p>`;
    }
}

bootstrap();
