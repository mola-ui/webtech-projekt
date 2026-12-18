<script setup>
import { computed, onMounted, ref } from 'vue';
import InstrumentForm from './components/InstrumentForm.vue';
import {
  createInstrument,
  deleteInstrument,
  fetchInstruments,
  toggleInstrumentWatchlist,
  updateInstrument,
} from './services/instrumentApi';

const instruments = ref([]);
const loading = ref(false);
const submitting = ref(false);
const errorMessage = ref('');
const successMessage = ref('');

// Filter, Suche, Sortierung & Watchlist (UC 5–8)
const selectedType = ref('ALL');
const searchQuery = ref('');
const watchlistOnly = ref(false);
const sortBy = ref('symbol-asc');

// Bearbeiten-Status (UC 3)
const editingInstrument = ref(null);

const TYPE_OPTIONS = ['ALL', 'Stock', 'ETF', 'Crypto', 'Pair'];

let feedbackTimer = null;
function showSuccess(text) {
  successMessage.value = text;
  errorMessage.value = '';
  if (feedbackTimer) clearTimeout(feedbackTimer);
  feedbackTimer = setTimeout(() => {
    successMessage.value = '';
  }, 4000);
}

// UC 1, UC 5, UC 6, UC 8: Daten laden
async function loadInstruments() {
  loading.value = true;
  errorMessage.value = '';
  try {
    instruments.value = await fetchInstruments({
      type: selectedType.value,
      q: searchQuery.value,
      watchlistOnly: watchlistOnly.value,
    });
  } catch (error) {
    errorMessage.value = error.message || 'Marktdaten konnten nicht geladen werden.';
  } finally {
    loading.value = false;
  }
}

// UC 7: Sortierung
const displayedInstruments = computed(() => {
  const list = [...instruments.value];
  switch (sortBy.value) {
    case 'price-desc':
      return list.sort((a, b) => (b.price ?? 0) - (a.price ?? 0));
    case 'price-asc':
      return list.sort((a, b) => (a.price ?? 0) - (b.price ?? 0));
    case 'name-asc':
      return list.sort((a, b) => (a.name ?? '').localeCompare(b.name ?? ''));
    case 'symbol-asc':
    default:
      return list.sort((a, b) => (a.symbol ?? '').localeCompare(b.symbol ?? ''));
  }
});

// UC 7: Markt-Kennzahlen
const stats = computed(() => {
  const total = displayedInstruments.value.length;
  const watchlistCount = displayedInstruments.value.filter((item) => item.watchlist).length;
  const avgPrice =
    total > 0
      ? displayedInstruments.value.reduce((sum, item) => sum + Number(item.price || 0), 0) / total
      : 0;

  const byType = displayedInstruments.value.reduce((acc, item) => {
    const key = item.type || 'Sonstige';
    acc[key] = (acc[key] || 0) + 1;
    return acc;
  }, {});

  return { total, watchlistCount, avgPrice, byType };
});

// UC 2 & UC 3: Neues Instrument anlegen oder bestehendes aktualisieren
async function handleSaveInstrument({ id, payload }) {
  submitting.value = true;
  errorMessage.value = '';
  try {
    if (id) {
      await updateInstrument(id, payload);
      editingInstrument.value = null;
      showSuccess(`Instrument ${payload.symbol} wurde aktualisiert.`);
    } else {
      await createInstrument(payload);
      showSuccess(`Instrument ${payload.symbol} wurde gespeichert.`);
    }
    await loadInstruments();
  } catch (error) {
    errorMessage.value = error.message || 'Speichern fehlgeschlagen.';
  } finally {
    submitting.value = false;
  }
}

function startEditing(instrument) {
  if (!instrument.id) {
    errorMessage.value =
      'Das ist noch ein Beispiel-Eintrag ohne Datenbank-ID. Lege zuerst ein eigenes Instrument an.';
    return;
  }
  editingInstrument.value = { ...instrument };
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

function cancelEditing() {
  editingInstrument.value = null;
}

// UC 8: Watchlist umschalten
async function handleToggleWatchlist(instrument) {
  if (!instrument.id) {
    errorMessage.value =
      'Beispiel-Einträge ohne ID können nicht in der Datenbank geändert werden. Lege zuerst ein Instrument an.';
    return;
  }

  errorMessage.value = '';
  try {
    const updated = await toggleInstrumentWatchlist(instrument.id);
    const index = instruments.value.findIndex((item) => item.id === instrument.id);
    if (index !== -1) {
      instruments.value[index] = updated;
    }
    if (watchlistOnly.value && !updated.watchlist) {
      await loadInstruments();
    }
    showSuccess(
      updated.watchlist
        ? `${updated.symbol} zur Watchlist hinzugefügt.`
        : `${updated.symbol} von der Watchlist entfernt.`
    );
  } catch (error) {
    errorMessage.value = error.message || 'Watchlist-Status konnte nicht geändert werden.';
  }
}

// UC 4: Instrument löschen (mit Sicherheitsabfrage)
async function handleDeleteInstrument(instrument) {
  if (!instrument.id) {
    errorMessage.value = 'Beispiel-Einträge ohne Datenbank-ID können nicht gelöscht werden.';
    return;
  }

  const confirmed = window.confirm(
    `Möchtest du "${instrument.name} (${instrument.symbol})" wirklich löschen?`
  );
  if (!confirmed) return;

  errorMessage.value = '';
  try {
    await deleteInstrument(instrument.id);
    if (editingInstrument.value?.id === instrument.id) {
      editingInstrument.value = null;
    }
    await loadInstruments();
    showSuccess(`Instrument ${instrument.symbol} wurde gelöscht.`);
  } catch (error) {
    errorMessage.value = error.message || 'Löschen fehlgeschlagen.';
  }
}

function resetFilters() {
  selectedType.value = 'ALL';
  searchQuery.value = '';
  watchlistOnly.value = false;
  sortBy.value = 'symbol-asc';
  loadInstruments();
}

function formatPrice(value) {
  const num = Number(value);
  if (!Number.isFinite(num)) return '-';
  return new Intl.NumberFormat('de-DE', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 4,
  }).format(num);
}

onMounted(() => {
  loadInstruments();
});
</script>

<template>
  <main class="terminal-page">
    <header class="terminal-header">
      <div>
        <p class="eyebrow">HTW BERLIN · WEBTECH PROJECT</p>
        <h1>Aggregated Market Terminal</h1>
        <p class="subtitle">
          Aktien, ETFs, Krypto und Währungspaare aus verschiedenen Quellen gebündelt verwalten.
        </p>
      </div>
      <button type="button" class="btn btn-secondary" :disabled="loading" @click="loadInstruments">
        {{ loading ? 'Aktualisiere...' : 'Daten neu laden' }}
      </button>
    </header>

    <p v-if="successMessage" class="alert alert-success" role="status">
      {{ successMessage }}
    </p>
    <p v-if="errorMessage" class="alert alert-error" role="alert">
      {{ errorMessage }}
    </p>

    <!-- UC 7: Markt-Kennzahlen -->
    <section class="stats-grid" aria-label="Markt-Kennzahlen">
      <div class="stat-card">
        <span class="stat-label">Angezeigte Assets</span>
        <strong class="stat-value">{{ stats.total }}</strong>
      </div>
      <div class="stat-card">
        <span class="stat-label">Auf Watchlist</span>
        <strong class="stat-value">{{ stats.watchlistCount }}</strong>
      </div>
      <div class="stat-card">
        <span class="stat-label">Durchschnittspreis</span>
        <strong class="stat-value">{{ formatPrice(stats.avgPrice) }}</strong>
      </div>
      <div class="stat-card">
        <span class="stat-label">Verteilung nach Typ</span>
        <div class="type-pills">
          <span v-for="(count, typeName) in stats.byType" :key="typeName" class="pill">
            {{ typeName }}: {{ count }}
          </span>
          <span v-if="Object.keys(stats.byType).length === 0" class="muted">Keine Daten</span>
        </div>
      </div>
    </section>

    <!-- UC 2 & UC 3: Formular -->
    <InstrumentForm
      :editing-instrument="editingInstrument"
      :submitting="submitting"
      @save="handleSaveInstrument"
      @cancel="cancelEditing"
    />

    <!-- UC 5, UC 6, UC 7, UC 8: Filter, Suche & Sortierung -->
    <section class="card controls-card">
      <div class="controls-row">
        <div class="field">
          <label for="search-input">Suche (Symbol, Name, Quelle)</label>
          <input
            id="search-input"
            v-model="searchQuery"
            type="search"
            placeholder="z. B. Apple, BTC, Xetra..."
            @input="loadInstruments"
          />
        </div>

        <div class="field">
          <label for="type-filter">Asset-Klasse</label>
          <select id="type-filter" v-model="selectedType" @change="loadInstruments">
            <option v-for="typeOption in TYPE_OPTIONS" :key="typeOption" :value="typeOption">
              {{ typeOption === 'ALL' ? 'Alle Klassen' : typeOption }}
            </option>
          </select>
        </div>

        <div class="field">
          <label for="sort-select">Sortierung</label>
          <select id="sort-select" v-model="sortBy">
            <option value="symbol-asc">Symbol (A–Z)</option>
            <option value="name-asc">Name (A–Z)</option>
            <option value="price-desc">Preis (absteigend)</option>
            <option value="price-asc">Preis (aufsteigend)</option>
          </select>
        </div>

        <div class="field checkbox-field">
          <label class="checkbox-label">
            <input v-model="watchlistOnly" type="checkbox" @change="loadInstruments" />
            <span>Nur Watchlist</span>
          </label>
        </div>

        <button type="button" class="btn btn-secondary" @click="resetFilters">
          Filter zurücksetzen
        </button>
      </div>
    </section>

    <!-- UC 1, UC 3, UC 4, UC 8: Marktübersicht -->
    <section class="card table-card">
      <div class="card-header">
        <h2>Marktübersicht</h2>
        <span class="muted">{{ displayedInstruments.length }} Einträge</span>
      </div>

      <div v-if="loading" class="empty-state">Lade Marktdaten...</div>

      <div v-else-if="displayedInstruments.length === 0" class="empty-state">
        Keine Instrumente für die aktuellen Filter gefunden.
      </div>

      <div v-else class="table-wrapper">
        <table class="market-table">
          <thead>
            <tr>
              <th>Watchlist</th>
              <th>Symbol</th>
              <th>Name</th>
              <th>Typ</th>
              <th class="num">Preis</th>
              <th>Quelle</th>
              <th class="actions-col">Aktionen</th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="item in displayedInstruments"
              :key="item.id ?? `${item.symbol}-${item.source}`"
              :class="{ 'row-watchlist': item.watchlist }"
            >
              <td>
                <button
                  type="button"
                  class="star-btn"
                  :class="{ active: item.watchlist }"
                  :title="item.watchlist ? 'Von Watchlist entfernen' : 'Auf Watchlist setzen'"
                  @click="handleToggleWatchlist(item)"
                >
                  {{ item.watchlist ? '★' : '☆' }}
                </button>
              </td>
              <td class="symbol-cell">{{ item.symbol }}</td>
              <td>{{ item.name }}</td>
              <td>
                <span class="type-badge">{{ item.type }}</span>
              </td>
              <td class="num price-cell">{{ formatPrice(item.price) }}</td>
              <td>{{ item.source || 'Manuell' }}</td>
              <td class="actions-cell">
                <button type="button" class="btn btn-small" @click="startEditing(item)">
                  Bearbeiten
                </button>
                <button
                  type="button"
                  class="btn btn-small btn-danger"
                  @click="handleDeleteInstrument(item)"
                >
                  Löschen
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </main>
</template>

<style>
:root {
  color-scheme: dark;
  --bg: #0b1020;
  --panel: #131a2e;
  --panel-alt: #1a233d;
  --border: #273252;
  --text: #eef2ff;
  --muted: #94a3b8;
  --accent: #38bdf8;
  --accent-strong: #0284c7;
  --success: #22c55e;
  --danger: #ef4444;
  --gold: #facc15;
}

* {
  box-sizing: border-box;
}

body {
  margin: 0;
  font-family: Inter, system-ui, -apple-system, sans-serif;
  background: var(--bg);
  color: var(--text);
}

.terminal-page {
  max-width: 1180px;
  margin: 0 auto;
  padding: 2rem 1.25rem 4rem;
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
}

.terminal-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 1rem;
  flex-wrap: wrap;
}

.eyebrow {
  margin: 0 0 0.25rem;
  font-size: 0.75rem;
  letter-spacing: 0.08em;
  color: var(--accent);
  font-weight: 700;
}

h1 {
  margin: 0;
  font-size: 1.85rem;
}

h2 {
  margin: 0;
  font-size: 1.15rem;
}

.subtitle {
  margin: 0.35rem 0 0;
  color: var(--muted);
}

.card {
  background: var(--panel);
  border: 1px solid var(--border);
  border-radius: 12px;
  padding: 1.25rem;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 1rem;
  gap: 0.75rem;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(210px, 1fr));
  gap: 1rem;
}

.stat-card {
  background: var(--panel);
  border: 1px solid var(--border);
  border-radius: 12px;
  padding: 1rem 1.15rem;
  display: flex;
  flex-direction: column;
  gap: 0.4rem;
}

.stat-label {
  font-size: 0.8rem;
  color: var(--muted);
}

.stat-value {
  font-size: 1.45rem;
  font-variant-numeric: tabular-nums;
}

.type-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 0.35rem;
}

.pill,
.badge,
.type-badge {
  font-size: 0.75rem;
  padding: 0.2rem 0.55rem;
  border-radius: 999px;
  background: var(--panel-alt);
  border: 1px solid var(--border);
  color: var(--accent);
}

.instrument-form,
.controls-row {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(175px, 1fr));
  gap: 0.9rem;
  align-items: end;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
}

.field label {
  font-size: 0.82rem;
  color: var(--muted);
}

input[type='text'],
input[type='number'],
input[type='search'],
select {
  width: 100%;
  padding: 0.55rem 0.7rem;
  border-radius: 8px;
  border: 1px solid var(--border);
  background: var(--panel-alt);
  color: var(--text);
  font-size: 0.92rem;
}

input:focus,
select:focus {
  outline: 2px solid var(--accent);
  border-color: transparent;
}

.checkbox-field {
  justify-content: center;
  padding-bottom: 0.35rem;
}

.checkbox-label {
  display: inline-flex;
  align-items: center;
  gap: 0.5rem;
  cursor: pointer;
  color: var(--text) !important;
}

.form-actions {
  display: flex;
  gap: 0.6rem;
  flex-wrap: wrap;
}

.btn {
  padding: 0.58rem 0.95rem;
  border-radius: 8px;
  border: 1px solid transparent;
  font-weight: 600;
  cursor: pointer;
  font-size: 0.88rem;
}

.btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.btn-primary {
  background: var(--accent-strong);
  color: #fff;
}

.btn-secondary {
  background: var(--panel-alt);
  border-color: var(--border);
  color: var(--text);
}

.btn-small {
  padding: 0.35rem 0.65rem;
  font-size: 0.8rem;
  background: var(--panel-alt);
  border-color: var(--border);
  color: var(--text);
}

.btn-danger {
  border-color: rgba(239, 68, 68, 0.45);
  color: #fca5a5;
}

.alert {
  margin: 0;
  padding: 0.75rem 1rem;
  border-radius: 8px;
  font-size: 0.9rem;
  grid-column: 1 / -1;
}

.alert-error {
  background: rgba(239, 68, 68, 0.14);
  border: 1px solid rgba(239, 68, 68, 0.45);
  color: #fecaca;
}

.alert-success {
  background: rgba(34, 197, 94, 0.14);
  border: 1px solid rgba(34, 197, 94, 0.45);
  color: #bbf7d0;
}

.table-wrapper {
  overflow-x: auto;
}

.market-table {
  width: 100%;
  border-collapse: collapse;
}

.market-table th,
.market-table td {
  padding: 0.75rem 0.65rem;
  border-bottom: 1px solid var(--border);
  text-align: left;
}

.market-table th {
  font-size: 0.8rem;
  text-transform: uppercase;
  letter-spacing: 0.04em;
  color: var(--muted);
}

.num {
  text-align: right !important;
  font-variant-numeric: tabular-nums;
}

.symbol-cell {
  font-weight: 700;
  color: var(--accent);
}

.price-cell {
  font-weight: 600;
}

.row-watchlist {
  background: rgba(250, 204, 21, 0.05);
}

.star-btn {
  background: transparent;
  border: none;
  font-size: 1.2
}