package com.empresa.crudmixto.controller;

import com.empresa.crudmixto.entity.Proyecto;
import com.empresa.crudmixto.entity.Tarea;
import com.empresa.crudmixto.repository.ProyectoRepository;

import java.util.ArrayList;
import java.util.List;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@Controller
@RequestMapping("/proyectos") // <-- prefijo para vistas
public class ProyectoViewController {

    private final ProyectoRepository repo;

    public ProyectoViewController(ProyectoRepository repo) {
        this.repo = repo;
    }

    @GetMapping("/lista")
    public String listar(Model model) {
        model.addAttribute("proyectos", repo.findAll());
        return "proyectos"; // busca proyectos.html
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("proyecto", new Proyecto());
        return "formProyecto";
    }

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute Proyecto proyecto) {
        repo.save(proyecto);
        return "redirect:/proyectos/lista";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable String id, Model model) {
        Proyecto proyecto = repo.findById(id).orElseThrow();
        if (proyecto.getTareas() == null) {
            proyecto.setTareas(new ArrayList<>());
        }
        model.addAttribute("proyecto", proyecto);
        return "formProyecto";
    }


    @GetMapping("/eliminar/{id}")
    public String eliminar(@PathVariable String id) {
        repo.deleteById(id);
        return "redirect:/proyectos/lista";
    }

    @GetMapping("/exportar/excel")
    public void exportarExcel(HttpServletResponse response) throws IOException {
        List<Proyecto> proyectos = repo.findAll();

        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Proyectos");

        // Crear fila de encabezado
        Row headerRow = sheet.createRow(0);
        headerRow.createCell(0).setCellValue("ID");
        headerRow.createCell(1).setCellValue("Nombre");
        headerRow.createCell(2).setCellValue("Descripción");
        headerRow.createCell(3).setCellValue("Empleado ID");
        headerRow.createCell(4).setCellValue("Tareas");

        // Llenar datos
        int rowNum = 1;
        for (Proyecto proy : proyectos) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(proy.getId());
            row.createCell(1).setCellValue(proy.getNombre());
            row.createCell(2).setCellValue(proy.getDescripcion());
            row.createCell(3).setCellValue(proy.getEmpleadoId() != null ? proy.getEmpleadoId().toString() : "");

            String tareasStr = "";
            if (proy.getTareas() != null) {
                for (Tarea t : proy.getTareas()) {
                    tareasStr += t.getTitulo() + " (" + t.getEstado() + "); ";
                }
            }
            row.createCell(4).setCellValue(tareasStr);
        }

        // Configurar respuesta
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=proyectos.xlsx");

        workbook.write(response.getOutputStream());
        workbook.close();
    }

    @GetMapping("/exportar/pdf")
    public void exportarPDF(HttpServletResponse response) throws IOException {
        List<Proyecto> proyectos = repo.findAll();

        PDDocument document = new PDDocument();
        PDPage page = new PDPage();
        document.addPage(page);

        PDPageContentStream contentStream = new PDPageContentStream(document, page);
        contentStream.setFont(PDType1Font.HELVETICA_BOLD, 12);
        contentStream.beginText();
        contentStream.newLineAtOffset(25, 750);
        contentStream.showText("Lista de Proyectos");
        contentStream.endText();

        contentStream.setFont(PDType1Font.HELVETICA, 10);
        float yPosition = 720;
        for (Proyecto proy : proyectos) {
            contentStream.beginText();
            contentStream.newLineAtOffset(25, yPosition);
            String tareasStr = "";
            if (proy.getTareas() != null) {
                for (Tarea t : proy.getTareas()) {
                    tareasStr += t.getTitulo() + " (" + t.getEstado() + "); ";
                }
            }
            contentStream.showText("ID: " + proy.getId() + ", Nombre: " + proy.getNombre() + ", Descripción: " + proy.getDescripcion() + ", Empleado ID: " + (proy.getEmpleadoId() != null ? proy.getEmpleadoId() : "") + ", Tareas: " + tareasStr);
            contentStream.endText();
            yPosition -= 15;
        }

        contentStream.close();

        // Configurar respuesta
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=proyectos.pdf");

        document.save(response.getOutputStream());
        document.close();
    }
}
