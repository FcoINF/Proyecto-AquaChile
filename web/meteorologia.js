const coordenadas = [
  [-42.05, -73.05], [-43.13, -73.35], [-47.65, -75.12],
  [-42.55, -74.38], [-43.65, -74.05], [-37, -73.62]
];

async function consultar(url, latitud, longitud, options) {
  const query = new URLSearchParams({ latitude: latitud, longitude: longitud, ...options });
  const response = await fetch(`${url}?${query}`, { signal: AbortSignal.timeout(12000) });
  if (!response.ok) throw new Error('No se pudo consultar Open-Meteo.');
  return response.json();
}

export async function pronosticoMaritimo(centroId) {
  const point = coordenadas[Number(centroId.split('-')[1]) - 1];
  if (!point) throw new Error('Selecciona un centro de cultivo.');
  const data = await consultar('https://marine-api.open-meteo.com/v1/marine', ...point, {
    current: 'wave_height,wave_period,wave_direction,sea_surface_temperature', timeformat: 'unixtime'
  });
  if (!data.current || !Number.isFinite(data.current.time)) throw new Error('Pronóstico marítimo no disponible.');
  return {
    latitudModelo: data.latitude, longitudModelo: data.longitude,
    consultadaEn: Date.now(), horaModelo: data.current.time * 1000,
    alturaOla: data.current.wave_height, periodoOla: data.current.wave_period,
    direccionOla: data.current.wave_direction, temperaturaSuperficial: data.current.sea_surface_temperature
  };
}

export async function pronosticoUbicacion() {
  if (!navigator.geolocation) throw new Error('El navegador no ofrece acceso a la ubicación.');
  const position = await new Promise((resolve, reject) => navigator.geolocation.getCurrentPosition(resolve,
    () => reject(new Error('No se pudo obtener la ubicación.')), { timeout: 9000, maximumAge: 300000 }));
  const data = await consultar('https://api.open-meteo.com/v1/forecast', position.coords.latitude, position.coords.longitude, {
    current: 'temperature_2m,wind_speed_10m', daily: 'precipitation_probability_max', forecast_days: '1',
    wind_speed_unit: 'kn', timezone: 'auto'
  });
  return data;
}
