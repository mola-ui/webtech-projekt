
<script setup>
import { reactive, ref, watch, computed } from 'vue';

const props = defineProps({
  editingInstrument: {
    type: Object,
    default: null,
  },
  submitting: {
    type: Boolean,
    default: false,
  },
});

const emit = defineEmits(['save', 'cancel']);

const ASSET_TYPES = ['Stock', 'ETF', 'Crypto', 'Pair'];

const form = reactive({
  symbol: '',
  name: '',
  type: 'Stock',
  price: '',
  source: '',
  watchlist: false,
});

const validationError = ref('');

const isEditMode = computed(() => Boolean(props.editingInstrument?.id));

function resetForm() {
  form.symbol = '';
  form.name = '';
  form.type = 'Stock';
  form.price = '';
  form.source = '';
  form.watchlist = false;
  validationError.value = '';
}

watch(
  () => props.editingInstrument,
  (instrument) => {
    validationError.value = '';
    if (instrument) {
      form.symbol = instrument.symbol ?? '';
      form.name = instrument.name ?? '';
      form.type = instrument.type ?? 'Stock';
      form.price = instrument.price ?? '';
      form.source = instrument.source ?? '';
      form.watchlist = Boolean(instrument.watchlist);
    } else {
      resetForm();
    }
  },
  { immediate: true }
);

function handleSubmit() {
  validationError.value = '';

  const symbol = form.symbol.trim().toUpperCase();
  const name = form.name.trim();
  const type = form.type.trim();
  const source = form.source.trim();
  const numericPrice = Number(form.price);

  if (!symbol || !name || !type) {
    validationError.value = 'Bitte fülle Symbol, Name und Asset-Klasse aus.';
    return;
  }

  if (symbol.length > 20) {
    validationError.value = 'Das Symbol darf maximal 20 Zeichen lang sein.';
    return;
  }

  if (!Number.isFinite(numericPrice) || numericPrice <= 0) {
    validationError.value = 'Der Preis muss eine gültige Zahl größer als 0 sein.';
    return;
  }

  emit('save', {
    id: props.editingInstrument?.id ?? null,
    payload: {
      symbol,
      name,
      type,
      price: numericPrice,
      source: source || 'Manuell',
      watchlist: form.watchlist,
    },
  });

  if (!isEditMode.value) {
    resetForm();
  }
}
</script>

<template>
  <section class="card form-card">
    <div class="card-header">
      <h2>{{ isEditMode ? `Instrument bearbeiten (#${editingInstrument.id})` : 'Neues Instrument anlegen' }}</h2>
      <span class="badge">{{ isEditMode ? 'PUT /api/instruments' : 'POST /api/instruments' }}</span>
    </div>

    <form class="instrument-form" novalidate @submit.prevent="handleSubmit">
      <div class="field">
        <label for="symbol">Symbol *</label>
        <input
          id="symbol"
          v-model="form.symbol"
          type="text"
          maxlength="20"
          placeholder="z. B. AAPL, VWCE, BTC, EURUSD"
          required
        />
      </div>

      <div class="field">
        <label for="name">Name *</label>
        <input
          id="name"
          v-model="form.name"
          type="text"
          maxlength="120"
          placeholder="z. B. Apple Inc."
          required
        />
      </div>

      <div class="field">
        <label for="type">Asset-Klasse *</label>
        <select id="type" v-model="form.type">
          <option v-for="assetType in ASSET_TYPES" :key="assetType" :value="assetType">
            {{ assetType }}
          </option>
        </select>
      </div>

      <div class="field">
        <label for="price">Preis (USD/EUR) *</label>
        <input
          id="price"
          v-model="form.price"
          type="number"
          step="any"
          min="0.000001"
          placeholder="z. B. 227.45"
          required
        />
      </div>

      <div class="field">
        <label for="source">Datenquelle</label>
        <input
          id="source"
          v-model="form.source"
          type="text"
          maxlength="120"
          placeholder="z. B. Yahoo Finance, Xetra, CoinGecko"
        />
      </div>

      <div class="field checkbox-field">
        <label class="checkbox-label">
          <input v-model="form.watchlist" type="checkbox" />
          <span>Auf Watchlist setzen</span>
        </label>
      </div>

      <p v-if="validationError" class="alert alert-error" role="alert">
        {{ validationError }}
      </p>

      <div class="form-actions">
        <button type="submit" class="btn btn-primary" :disabled="submitting">
          {{ submitting ? 'Speichere...' : isEditMode ? 'Änderungen speichern' : 'Instrument hinzufügen' }}
        </button>

        <button
          v-if="isEditMode"
          type="button"
          class="btn btn-secondary"
          :disabled="submitting"
          @click="emit('cancel')"
        >
          Abbrechen
        </button>
      </div>
    </form>
  </section>
</template>
