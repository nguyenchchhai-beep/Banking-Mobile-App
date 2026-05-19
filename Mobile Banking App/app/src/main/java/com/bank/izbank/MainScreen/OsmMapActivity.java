package com.bank.izbank.MainScreen;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import com.bank.izbank.R;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationResult;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public class OsmMapActivity extends AppCompatActivity {

    private static final int REQUEST_PERMISSIONS_REQUEST_CODE = 1;

    private MapView map = null;
    private FusedLocationProviderClient fusedLocationClient;
    private GeoPoint userLocation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Configuration.getInstance().setUserAgentValue(getPackageName());

        setContentView(R.layout.activity_osm_map);

        map = findViewById(R.id.map);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        requestPermissionsIfNecessary(new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.INTERNET
        });

        if (checkPermissions()) {
            getUserLocationAndShowBanks();
        }
    }

    private boolean checkPermissions() {
        return ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void getUserLocationAndShowBanks() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Chưa cấp quyền vị trí", Toast.LENGTH_SHORT).show();
            return;
        }

        LocationRequest locationRequest = LocationRequest.create();
        locationRequest.setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY);
        locationRequest.setInterval(10000); // 10 giây
        locationRequest.setFastestInterval(5000);

        LocationCallback locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                if (locationResult == null) {
                    Toast.makeText(OsmMapActivity.this, "Không lấy được vị trí hiện tại", Toast.LENGTH_SHORT).show();
                    return;
                }
                Location location = locationResult.getLastLocation();
                if (location != null) {
                    userLocation = new GeoPoint(location.getLatitude(), location.getLongitude());

                    map.getController().setZoom(15.0);
                    map.getController().setCenter(userLocation);

                    Marker userMarker = new Marker(map);
                    userMarker.setPosition(userLocation);
                    userMarker.setTitle("Vị trí của bạn");
                    map.getOverlays().add(userMarker);

                    fetchNearbyBanks(location.getLatitude(), location.getLongitude());

                    map.invalidate();

                    fusedLocationClient.removeLocationUpdates(this);
                }
            }
        };

        try {
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, null);
        } catch (SecurityException e) {
            e.printStackTrace();
            Toast.makeText(this, "Không có quyền truy cập vị trí", Toast.LENGTH_SHORT).show();
        }
    }


    private void fetchNearbyBanks(double lat, double lon) {
        String query = "[out:json];node[\"amenity\"=\"bank\"](around:2000," + lat + "," + lon + ");out;";

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://overpass-api.de/api/")
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        OverpassAPI api = retrofit.create(OverpassAPI.class);
        Call<OverpassResponse> call = api.getBanks(query);

        call.enqueue(new Callback<OverpassResponse>() {
            @Override
            public void onResponse(Call<OverpassResponse> call, Response<OverpassResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<OverpassResponse.Element> banks = response.body().elements;
                    if (banks.isEmpty()) {
                        Toast.makeText(OsmMapActivity.this, "Không tìm thấy ngân hàng gần đây", Toast.LENGTH_SHORT).show();
                    } else {
                        showBanksOnMap(banks);
                        OverpassResponse.Element nearestBank = findNearestBank(banks, userLocation);
                        if (nearestBank != null) {
                            fetchRoute(userLocation, new GeoPoint(nearestBank.lat, nearestBank.lon));
                        }
                    }
                } else {
                    Toast.makeText(OsmMapActivity.this, "Không tìm thấy ngân hàng gần đây", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<OverpassResponse> call, Throwable t) {
                Toast.makeText(OsmMapActivity.this, "Lỗi khi lấy dữ liệu ngân hàng: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showBanksOnMap(List<OverpassResponse.Element> banks) {
        for (OverpassResponse.Element bank : banks) {
            GeoPoint point = new GeoPoint(bank.lat, bank.lon);
            Marker marker = new Marker(map);
            marker.setPosition(point);
            marker.setTitle(bank.tags != null && bank.tags.name != null ? bank.tags.name : "Ngân hàng");
            map.getOverlays().add(marker);
        }
        map.invalidate();
    }

    // Tìm ngân hàng gần nhất
    private OverpassResponse.Element findNearestBank(List<OverpassResponse.Element> banks, GeoPoint userLocation) {
        OverpassResponse.Element nearest = null;
        double minDistance = Double.MAX_VALUE;

        for (OverpassResponse.Element bank : banks) {
            GeoPoint bankPoint = new GeoPoint(bank.lat, bank.lon);
            double distance = userLocation.distanceToAsDouble(bankPoint);  // mét
            if (distance < minDistance) {
                minDistance = distance;
                nearest = bank;
            }
        }
        return nearest;
    }

    // Gọi OSRM để lấy tuyến đường
    private void fetchRoute(GeoPoint start, GeoPoint end) {
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://router.project-osrm.org/")

                .addConverterFactory(GsonConverterFactory.create())
                .build();

        OsrmAPI osrmAPI = retrofit.create(OsrmAPI.class);

        Call<OsrmResponse> call = osrmAPI.getRoute(
                start.getLongitude(), start.getLatitude(),
                end.getLongitude(), end.getLatitude(),
                "full", "geojson"
        );

        call.enqueue(new Callback<OsrmResponse>() {
            @Override
            public void onResponse(Call<OsrmResponse> call, Response<OsrmResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().routes != null && !response.body().routes.isEmpty()) {
                    OsrmResponse.Route route = response.body().routes.get(0);
                    drawRouteOnMap(route.geometry.coordinates);
                } else {
                    Toast.makeText(OsmMapActivity.this, "Không lấy được tuyến đường", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<OsrmResponse> call, Throwable t) {
                Toast.makeText(OsmMapActivity.this, "Lỗi lấy tuyến đường: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    // Vẽ tuyến đường trên bản đồ
    private void drawRouteOnMap(List<List<Double>> coordinates) {
        Polyline roadOverlay = new Polyline();
        List<GeoPoint> geoPoints = new ArrayList<>();
        for (List<Double> coord : coordinates) {
            double lon = coord.get(0);
            double lat = coord.get(1);
            geoPoints.add(new GeoPoint(lat, lon));
        }
        roadOverlay.setPoints(geoPoints);
        roadOverlay.setColor(Color.BLUE);
        roadOverlay.setWidth(8.0f);

        map.getOverlays().add(roadOverlay);
        map.invalidate();
    }

    private void requestPermissionsIfNecessary(String[] permissions) {
        for (String permission : permissions) {
            if (ActivityCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, permissions, REQUEST_PERMISSIONS_REQUEST_CODE);
                break;
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_PERMISSIONS_REQUEST_CODE) {
            boolean granted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    granted = false;
                    break;
                }
            }
            if (granted) {
                getUserLocationAndShowBanks();
            } else {
                Toast.makeText(this, "Bạn cần cấp quyền vị trí để dùng bản đồ", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        map.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        map.onPause();
    }

    // Retrofit interface Overpass API
    public interface OverpassAPI {
        @FormUrlEncoded
        @POST("interpreter")
        Call<OverpassResponse> getBanks(@Field("data") String query);
    }

    // Retrofit interface OSRM API
    public interface OsrmAPI {
        @GET("route/v1/driving/{start_lon},{start_lat};{end_lon},{end_lat}")
        Call<OsrmResponse> getRoute(
                @Path("start_lon") double startLon,
                @Path("start_lat") double startLat,
                @Path("end_lon") double endLon,
                @Path("end_lat") double endLat,
                @Query("overview") String overview,
                @Query("geometries") String geometries
        );
    }

    // Models nhận dữ liệu Overpass API
    public static class OverpassResponse {
        public List<Element> elements;

        public static class Element {
            public long id;
            public double lat;
            public double lon;
            public Tags tags;

            public static class Tags {
                public String name;
                public String amenity;
            }
        }
    }

    // Models nhận dữ liệu OSRM API
    public static class OsrmResponse {
        public List<Route> routes;

        public static class Route {
            public Geometry geometry;
        }

        public static class Geometry {
            public String type; // "LineString"
            public List<List<Double>> coordinates;  // [lon, lat]
        }
    }
}
