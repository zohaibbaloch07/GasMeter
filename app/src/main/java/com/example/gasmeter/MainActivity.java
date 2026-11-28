
package com.example.gasmeter;

import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private ImageView imgPreview;
    private EditText edtCurrentReading, edtPrevReading, edtDaysPassed, edtRatePerUnit;
    private TextView txtResult;

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    imgPreview.setImageURI(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        imgPreview = findViewById(R.id.imgPreview);
        edtCurrentReading = findViewById(R.id.edtCurrentReading);
        edtPrevReading = findViewById(R.id.edtPrevReading);
        edtDaysPassed = findViewById(R.id.edtDaysPassed);
        edtRatePerUnit = findViewById(R.id.edtRatePerUnit);
        txtResult = findViewById(R.id.txtResult);

        Button btnPickPhoto = findViewById(R.id.btnPickPhoto);
        Button btnCalculate = findViewById(R.id.btnCalculate);

        btnPickPhoto.setOnClickListener(v -> pickImageLauncher.launch("image/*"));

        btnCalculate.setOnClickListener(v -> {
            try {
                double curr = Double.parseDouble(edtCurrentReading.getText().toString().trim());
                double prev = Double.parseDouble(edtPrevReading.getText().toString().trim());
                int days = Integer.parseInt(edtDaysPassed.getText().toString().trim());
                double rate = Double.parseDouble(edtRatePerUnit.getText().toString().trim());

                if (days <= 0 || days > 31) {
                    Toast.makeText(this, "Days 1 se 31 ke darmiyan rakhein", Toast.LENGTH_SHORT).show();
                    return;
                }

                BillCalculator.Result res = BillCalculator.calculate(curr, prev, days, rate);
                String summary = String.format(
                        Locale.getDefault(),
                        "Used Units: %.2f\nMonthly Est. Units: %.2f\nEstimated Bill: Rs. %.0f",
                        res.usedUnits,
                        res.projectedMonthlyUnits,
                        res.estimatedBill
                );
                txtResult.setText(summary);

            } catch (NumberFormatException e) {
                Toast.makeText(this, "Sab fields mein sahi numbers likhein", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
