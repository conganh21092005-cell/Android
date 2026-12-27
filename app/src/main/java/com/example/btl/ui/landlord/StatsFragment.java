package com.example.btl.ui.landlord;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.btl.R;
import com.example.btl.data.entity.Invoice;
import com.example.btl.data.entity.Room;
import com.example.btl.data.entity.UtilityReading;
import com.example.btl.util.FormatUtils;
import com.example.btl.util.NotificationHelper;
import com.example.btl.viewmodel.LandlordViewModel;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Tab 5 Chủ trọ: Thống kê MPAndroidChart (BarChart Doanh thu/Lợi nhuận, PieChart Lấp đầy,
 * LineChart Điện/Nước) và Quản lý công nợ.
 */
public class StatsFragment extends Fragment {

    private LandlordViewModel viewModel;
    private TextView tvRevenue, tvDebt, tvOccupancy, tvDebtList;
    private BarChart barChart;
    private PieChart pieChart;
    private LineChart lineChart;
    private final List<Invoice> unpaidCache = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_stats, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(requireActivity()).get(LandlordViewModel.class);

        tvRevenue = view.findViewById(R.id.tvTotalRevenue);
        tvDebt = view.findViewById(R.id.tvTotalDebt);
        tvOccupancy = view.findViewById(R.id.tvOccupancy);
        tvDebtList = view.findViewById(R.id.tvDebtList);
        barChart = view.findViewById(R.id.barChartRevenue);
        pieChart = view.findViewById(R.id.pieChartRooms);
        lineChart = view.findViewById(R.id.lineChartUtility);

        view.findViewById(R.id.btnStatsRemind).setOnClickListener(v -> {
            if (unpaidCache.isEmpty()) {
                Toast.makeText(getContext(), "Hiện không có phòng nợ tiền!", Toast.LENGTH_SHORT).show();
                return;
            }
            NotificationHelper.send(requireContext(), "Nhắc nợ tiền phòng",
                    "Có " + unpaidCache.size() + " hóa đơn chưa thanh toán cần nhắc khách.");
            Toast.makeText(getContext(), "Đã gửi thông báo nhắc nợ!", Toast.LENGTH_SHORT).show();
        });

        viewModel.getInvoices().observe(getViewLifecycleOwner(), this::updateFinancialCharts);
        viewModel.getRooms().observe(getViewLifecycleOwner(), this::updateOccupancyChart);
        viewModel.getReadings().observe(getViewLifecycleOwner(), this::updateUtilityChart);
    }

    private void updateFinancialCharts(List<Invoice> invoices) {
        if (invoices == null) return;
        double paidTotal = 0;
        double debtTotal = 0;
        unpaidCache.clear();
        StringBuilder debtSb = new StringBuilder();
        Map<String, Double> monthlyRev = new LinkedHashMap<>();

        for (int i = invoices.size() - 1; i >= 0; i--) {
            Invoice inv = invoices.get(i);
            if (Invoice.STATUS_PAID.equals(inv.status)) {
                paidTotal += inv.totalAmount;
                monthlyRev.put(inv.month, monthlyRev.getOrDefault(inv.month, 0.0) + inv.totalAmount);
            } else {
                debtTotal += inv.totalAmount;
                unpaidCache.add(inv);
                debtSb.append("• ").append(inv.roomName)
                        .append(" (Kỳ ").append(inv.month).append("): ")
                        .append(FormatUtils.money(inv.totalAmount)).append("\n");
            }
        }

        tvRevenue.setText(FormatUtils.money(paidTotal));
        tvDebt.setText(FormatUtils.money(debtTotal));
        tvDebtList.setText(debtSb.length() == 0 ? "Tất cả phòng đã thanh toán đủ!" : debtSb.toString().trim());

        // Biểu đồ cột: Doanh thu vs Lợi nhuận ròng (80%)
        List<BarEntry> revEntries = new ArrayList<>();
        List<BarEntry> profitEntries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        int idx = 0;
        for (Map.Entry<String, Double> e : monthlyRev.entrySet()) {
            float revMil = (float) (e.getValue() / 1_000_000.0);
            revEntries.add(new BarEntry(idx, revMil));
            profitEntries.add(new BarEntry(idx, revMil * 0.8f));
            labels.add(e.getKey());
            idx++;
        }

        if (revEntries.isEmpty()) {
            barChart.clear();
            return;
        }
        BarDataSet dsRev = new BarDataSet(revEntries, "Doanh thu (Tr)");
        dsRev.setColor(Color.parseColor("#1565C0"));
        BarDataSet dsProfit = new BarDataSet(profitEntries, "Lợi nhuận (Tr)");
        dsProfit.setColor(Color.parseColor("#2E7D32"));

        BarData barData = new BarData(dsRev, dsProfit);
        barData.setBarWidth(0.35f);
        barChart.setData(barData);
        barChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        barChart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        barChart.getXAxis().setGranularity(1f);
        barChart.getXAxis().setCenterAxisLabels(true);
        barChart.getXAxis().setAxisMinimum(0f);
        barChart.getXAxis().setAxisMaximum(labels.size());
        barChart.getXAxis().setLabelCount(labels.size());
        barChart.groupBars(0f, 0.2f, 0.05f);
        barChart.getDescription().setEnabled(false);
        barChart.animateY(500);
        barChart.invalidate();
    }

    private void updateOccupancyChart(List<Room> rooms) {
        if (rooms == null || rooms.isEmpty()) {
            tvOccupancy.setText("0% (0/0)");
            pieChart.clear();
            return;
        }
        int occupied = 0, available = 0, deposited = 0, maint = 0;
        for (Room r : rooms) {
            if (Room.STATUS_OCCUPIED.equals(r.status)) occupied++;
            else if (Room.STATUS_AVAILABLE.equals(r.status)) available++;
            else if (Room.STATUS_DEPOSITED.equals(r.status)) deposited++;
            else maint++;
        }
        int pct = Math.round((occupied * 100f) / rooms.size());
        tvOccupancy.setText(pct + "% (" + occupied + "/" + rooms.size() + ")");

        List<PieEntry> entries = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        if (occupied > 0) { entries.add(new PieEntry(occupied, "Đang ở")); colors.add(Color.parseColor("#1565C0")); }
        if (available > 0) { entries.add(new PieEntry(available, "Trống")); colors.add(Color.parseColor("#2E7D32")); }
        if (deposited > 0) { entries.add(new PieEntry(deposited, "Đã cọc")); colors.add(Color.parseColor("#EF6C00")); }
        if (maint > 0) { entries.add(new PieEntry(maint, "Đang sửa")); colors.add(Color.parseColor("#C62828")); }

        PieDataSet ds = new PieDataSet(entries, "");
        ds.setColors(colors);
        ds.setValueTextColor(Color.WHITE);
        ds.setValueTextSize(12f);

        pieChart.setData(new PieData(ds));
        pieChart.setCenterText(pct + "%\nLấp đầy");
        pieChart.getDescription().setEnabled(false);
        pieChart.animateY(500);
        pieChart.invalidate();
    }

    private void updateUtilityChart(List<UtilityReading> readings) {
        if (readings == null || readings.isEmpty()) {
            lineChart.clear();
            return;
        }
        Map<String, Integer> elecByMonth = new LinkedHashMap<>();
        Map<String, Integer> waterByMonth = new LinkedHashMap<>();

        for (UtilityReading r : readings) {
            String key = String.format(Locale.getDefault(), "%02d/%d", r.month, r.year);
            elecByMonth.put(key, elecByMonth.getOrDefault(key, 0) + Math.max(0, r.eNew - r.eOld));
            waterByMonth.put(key, waterByMonth.getOrDefault(key, 0) + Math.max(0, r.wNew - r.wOld));
        }

        List<Entry> eEntries = new ArrayList<>();
        List<Entry> wEntries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        int idx = 0;
        for (String key : elecByMonth.keySet()) {
            Integer eVal = elecByMonth.get(key);
            Integer wVal = waterByMonth.get(key);
            eEntries.add(new Entry(idx, eVal != null ? eVal : 0));
            wEntries.add(new Entry(idx, wVal != null ? wVal : 0));
            labels.add(key);
            idx++;
        }

        LineDataSet dsE = new LineDataSet(eEntries, "Điện (kWh)");
        dsE.setColor(Color.parseColor("#EF6C00"));
        dsE.setCircleColor(Color.parseColor("#EF6C00"));
        dsE.setLineWidth(2.5f);

        LineDataSet dsW = new LineDataSet(wEntries, "Nước (m³)");
        dsW.setColor(Color.parseColor("#0288D1"));
        dsW.setCircleColor(Color.parseColor("#0288D1"));
        dsW.setLineWidth(2.5f);

        lineChart.setData(new LineData(dsE, dsW));
        lineChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        lineChart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        lineChart.getXAxis().setGranularity(1f);
        lineChart.getXAxis().setLabelCount(labels.size(), labels.size() > 1);
        lineChart.getDescription().setEnabled(false);
        lineChart.animateX(500);
        lineChart.invalidate();
    }
}
