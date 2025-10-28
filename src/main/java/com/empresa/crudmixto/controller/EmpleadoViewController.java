package com.empresa.crudmixto.controller;

import com.empresa.crudmixto.entity.Empleado;
import com.empresa.crudmixto.repository.EmpleadoRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

@Controller
@RequestMapping("/empleados") // <-- aquí solo vistas
public class EmpleadoViewController {

    private final EmpleadoRepository repo;

    public EmpleadoViewController(EmpleadoRepository repo) {
        this.repo = repo;
    }

    @GetMapping("/lista")
    public String listar(Model model) {
        model.addAttribute("empleados", repo.findAll());
        return "empleados"; // busca empleados.html en /templates
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        Empleado empleado = (Empleado) model.asMap().get("empleado");
        if (empleado == null) {
            empleado = new Empleado();
        }
        model.addAttribute("empleado", empleado);
        return "formEmpleado";
    }

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute Empleado empleado, RedirectAttributes redirectAttributes) {
        try {
            repo.save(empleado);
            return "redirect:/empleados/lista";
        } catch (DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute("error", "El email ya está registrado. Por favor, use un email diferente.");
            redirectAttributes.addFlashAttribute("empleado", empleado);
            return "redirect:/empleados/nuevo";
        }
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("empleado", repo.findById(id).orElseThrow());
        return "formEmpleado";
    }

    @GetMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id) {
        repo.deleteById(id);
        return "redirect:/empleados/lista";
    }

    @GetMapping("/exportar/excel")
    public void exportarExcel(HttpServletResponse response) throws IOException {
        List<Empleado> empleados = repo.findAll();

        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Empleados");

        // Crear fila de encabezado
        Row headerRow = sheet.createRow(0);
        headerRow.createCell(0).setCellValue("ID");
        headerRow.createCell(1).setCellValue("Nombre");
        headerRow.createCell(2).setCellValue("Cargo");
        headerRow.createCell(3).setCellValue("Salario");
        headerRow.createCell(4).setCellValue("Email");

        // Llenar datos
        int rowNum = 1;
        for (Empleado emp : empleados) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(emp.getId());
            row.createCell(1).setCellValue(emp.getNombre());
            row.createCell(2).setCellValue(emp.getCargo());
            row.createCell(3).setCellValue(emp.getSalario());
            row.createCell(4).setCellValue(emp.getEmail());
        }

        // Configurar respuesta
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=empleados.xlsx");

        workbook.write(response.getOutputStream());
        workbook.close();
    }

    @GetMapping("/exportar/pdf")
    public void exportarPDF(HttpServletResponse response) throws IOException {
        List<Empleado> empleados = repo.findAll();

        PDDocument document = new PDDocument();
        PDPage page = new PDPage();
        document.addPage(page);

        PDPageContentStream contentStream = new PDPageContentStream(document, page);
        contentStream.setFont(PDType1Font.HELVETICA_BOLD, 12);
        contentStream.beginText();
        contentStream.newLineAtOffset(25, 750);
        contentStream.showText("Lista de Empleados");
        contentStream.endText();

        contentStream.setFont(PDType1Font.HELVETICA, 10);
        float yPosition = 720;
        for (Empleado emp : empleados) {
            contentStream.beginText();
            contentStream.newLineAtOffset(25, yPosition);
            contentStream.showText("ID: " + emp.getId() + ", Nombre: " + emp.getNombre() + ", Cargo: " + emp.getCargo() + ", Salario: " + emp.getSalario() + ", Email: " + emp.getEmail());
            contentStream.endText();
            yPosition -= 15;
        }

        contentStream.close();

        // Configurar respuesta
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=empleados.pdf");

        document.save(response.getOutputStream());
        document.close();
    }
}
