// ★ 아래 API_KEY에 Google Places API 키를 입력하세요
const API_KEY = 'YOUR_GOOGLE_PLACES_API_KEY';

// Google Maps JavaScript API를 동적으로 로드 (프록시 불필요)
const mapsScript = document.createElement('script');
mapsScript.src = `https://maps.googleapis.com/maps/api/js?key=${API_KEY}&libraries=places&callback=initApp&language=ko`;
mapsScript.async = true;
mapsScript.defer = true;
document.head.appendChild(mapsScript);

const FOOD_TYPE_KO = {
  restaurant: '음식점',
  cafe: '카페',
  bar: '바/술집',
  bakery: '베이커리',
  meal_takeaway: '포장',
  meal_delivery: '배달',
  food: '음식',
};

let allPlaces = []; // 전체 풀 (별점 순 정렬된 상위 결과)
let service = null;

window.initApp = function () {
  const mapDiv = document.getElementById('map');
  const map = new google.maps.Map(mapDiv, {
    center: { lat: 37.6584, lng: 126.832 },
    zoom: 12,
  });
  service = new google.maps.places.PlacesService(map);
  loadAllPlaces();
};

function loadAllPlaces() {
  showLoading(true);
  showError(null);
  allPlaces = [];

  const collected = [];

  function handlePage(results, status, pagination) {
    if (status === google.maps.places.PlacesServiceStatus.OK) {
      collected.push(...results);
    }

    const hasMore = pagination && pagination.hasNextPage && collected.length < 60;
    if (hasMore) {
      setTimeout(() => pagination.nextPage(), 2000);
      return;
    }

    // 수집 완료 — 별점 있는 것만, 내림차순 정렬
    allPlaces = collected
      .filter(p => p.rating != null)
      .sort((a, b) => b.rating - a.rating || (b.user_ratings_total || 0) - (a.user_ratings_total || 0));

    showLoading(false);

    if (allPlaces.length === 0) {
      showError('별점 정보가 있는 음식점을 찾지 못했습니다.');
      return;
    }

    drawRandom();
  }

  service.textSearch(
    { query: '고양시 음식점', type: 'restaurant' },
    handlePage
  );
}

function drawRandom() {
  if (allPlaces.length === 0) return;

  // 전체 풀에서 5개 랜덤 추출
  const shuffled = [...allPlaces].sort(() => Math.random() - 0.5);
  const picks = shuffled.slice(0, 5);
  renderCards(picks);
}

function renderCards(places) {
  const grid = document.getElementById('grid');
  grid.innerHTML = '';

  places.forEach((place, i) => {
    const card = document.createElement('div');
    card.className = 'card';
    card.innerHTML = `
      <div class="card-rank">${i + 1}</div>
      <div class="card-name">${place.name}</div>
      <div class="card-rating">
        <span class="stars">${starsHTML(place.rating)}</span>
        <span class="rating-value">${place.rating.toFixed(1)}</span>
        <span class="review-count">(${(place.user_ratings_total || 0).toLocaleString()}개 리뷰)</span>
      </div>
      <span class="card-category">${categoryLabel(place.types)}</span>
      <div class="card-address">${place.vicinity || place.formatted_address || ''}</div>
    `;
    grid.appendChild(card);
  });
}

function starsHTML(rating) {
  const full = Math.floor(rating);
  const half = rating - full >= 0.5 ? 1 : 0;
  const empty = 5 - full - half;
  return '★'.repeat(full) + (half ? '½' : '') + '☆'.repeat(empty);
}

function categoryLabel(types) {
  for (const t of (types || [])) {
    if (FOOD_TYPE_KO[t]) return FOOD_TYPE_KO[t];
  }
  return '음식점';
}

function showLoading(on) {
  document.getElementById('loading').style.display = on ? 'flex' : 'none';
}

function showError(msg) {
  const el = document.getElementById('error');
  if (msg) {
    el.style.display = 'block';
    document.getElementById('errorMsg').textContent = msg;
  } else {
    el.style.display = 'none';
  }
}

document.getElementById('drawBtn').addEventListener('click', drawRandom);
