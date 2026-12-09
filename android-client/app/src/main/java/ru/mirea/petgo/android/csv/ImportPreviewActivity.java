package ru.mirea.petgo.android.csv;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import ru.mirea.petgo.android.R;
import ru.mirea.petgo.android.ui.common.UiFeedback;

public class ImportPreviewActivity
        extends AppCompatActivity {

    public static final String EXTRA_FILE_URI = "import_file_uri";

    public static final String EXTRA_MODE = "import_mode";

    private Uri fileUri;
    private ImportMode mode = ImportMode.ONLY_NEW;

    private ImportReport lastReport;

    private TextView summary;
    private MaterialButton applyButton;
    private ProgressBar progress;
    private RecyclerView recycler;
    private ImportErrorAdapter adapter;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        setContentView(R.layout.activity_import_preview);

        String uriString = getIntent().getStringExtra(EXTRA_FILE_URI);
        if (uriString == null) {
            finish();
            return;
        }
        fileUri = Uri.parse(uriString);

        String modeString = getIntent().getStringExtra(EXTRA_MODE);
        if (modeString != null) {
            try {
                mode = ImportMode.valueOf(modeString);
            } catch (IllegalArgumentException ignored) {
            }
        }

        MaterialToolbar toolbar = findViewById(R.id.importToolbar);
        UiFeedback.setupToolbar(this, toolbar, "Предпросмотр импорта");

        summary = findViewById(R.id.importSummary);
        applyButton = findViewById(R.id.importApplyButton);
        progress = findViewById(R.id.importProgress);
        recycler = findViewById(R.id.importErrorsRecycler);

        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ImportErrorAdapter();
        recycler.setAdapter(adapter);

        applyButton.setOnClickListener(v -> applyImport());

        runPreview();
    }

    private void runPreview() {
        setLoading(true);
        CsvImportHelper.upload(
                this,
                fileUri,
                mode,
                false,
                new CsvImportHelper.OnReport() {
                    @Override
                    public void onReport(ImportReport report) {
                        if (isFinishing() || isDestroyed())
                            return;
                        setLoading(false);
                        showReport(report);
                    }

                    @Override
                    public void onError(String message) {
                        if (isFinishing() || isDestroyed())
                            return;
                        setLoading(false);
                        Snackbar.make(
                                findViewById(android.R.id.content),
                                message,
                                Snackbar.LENGTH_LONG).show();
                    }
                });
    }

    private void applyImport() {
        if (lastReport == null)
            return;
        if (lastReport.getErrorRows() > 0) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Есть ошибки")
                    .setMessage(
                            "В файле " + lastReport.getErrorRows()
                                    + " ошибочных строк. "
                                    + "При импорте они будут пропущены. "
                                    + "Продолжить?")
                    .setNegativeButton("Отмена", null)
                    .setPositiveButton("Продолжить", (d, w) -> doApply())
                    .show();
        } else {
            doApply();
        }
    }

    private void doApply() {
        setLoading(true);
        CsvImportHelper.upload(
                this,
                fileUri,
                mode,
                true,
                new CsvImportHelper.OnReport() {
                    @Override
                    public void onReport(ImportReport report) {
                        if (isFinishing() || isDestroyed())
                            return;
                        setLoading(false);
                        showReport(report);
                        setResult(RESULT_OK);
                        Snackbar.make(
                                findViewById(android.R.id.content),
                                "Импорт применён",
                                Snackbar.LENGTH_LONG).show();
                    }

                    @Override
                    public void onError(String message) {
                        if (isFinishing() || isDestroyed())
                            return;
                        setLoading(false);
                        Snackbar.make(
                                findViewById(android.R.id.content),
                                message,
                                Snackbar.LENGTH_LONG).show();
                    }
                });
    }

    private void showReport(ImportReport report) {
        lastReport = report;

        summary.setText(
                "Всего строк: " + report.getTotalRows()
                        + "\nКорректных: " + report.getValidRows()
                        + "\nОшибочных: " + report.getErrorRows()
                        + "\nСоздать: " + report.getToCreate()
                        + "\nОбновить: " + report.getToUpdate()
                        + "\nПропущено: " + report.getSkipped()
                        + (report.isApplied()
                                ? "\n\nИмпорт применён"
                                : ""));

        adapter.submit(report.getErrors());

        applyButton.setEnabled(
                !report.isApplied()
                        && report.getValidRows() > 0);
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        applyButton.setEnabled(!loading && lastReport != null);
    }
}