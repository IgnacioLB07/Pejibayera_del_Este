//package com.pejibayeraEste.exception;
//
//import jakarta.servlet.http.HttpServletRequest;
//import org.springframework.dao.DataIntegrityViolationException;
//import org.springframework.http.HttpStatus;
//import org.springframework.security.access.AccessDeniedException;
//import org.springframework.ui.Model;
//import org.springframework.validation.BindException;
//import org.springframework.web.bind.MethodArgumentNotValidException;
//import org.springframework.web.bind.annotation.ControllerAdvice;
//import org.springframework.web.bind.annotation.ExceptionHandler;
//import org.springframework.web.bind.annotation.ResponseStatus;
//import org.springframework.web.servlet.NoHandlerFoundException;
//import org.springframework.web.servlet.resource.NoResourceFoundException;
//import org.springframework.web.servlet.mvc.support.RedirectAttributes;
//
//@ControllerAdvice
//public class ExceptionController {
//
//    @ExceptionHandler(AccessDeniedException.class)
//    @ResponseStatus(HttpStatus.FORBIDDEN)
//    public String handleAccessDenied(AccessDeniedException ex, Model model) {
//        model.addAttribute("mensaje", "No tiene permiso para acceder a esta sección.");
//        return "error/403";
//    }
//
//    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
//    @ResponseStatus(HttpStatus.NOT_FOUND)
//    public String handleNotFound(Exception ex, Model model) {
//        model.addAttribute("mensaje", "La página o el recurso que busca no existe.");
//        return "error/404";
//    }
//
//    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
//    public String handleValidation(Exception ex, RedirectAttributes redirectAttributes) {
//        redirectAttributes.addFlashAttribute("error", "Revise los datos del formulario. Hay campos inválidos.");
//        return "redirect:/";
//    }
//
//    @ExceptionHandler(IllegalArgumentException.class)
//    public String handleIllegalArgument(IllegalArgumentException ex, RedirectAttributes redirectAttributes) {
//        redirectAttributes.addFlashAttribute("error", ex.getMessage());
//        return "redirect:/";
//    }
//
//    @ExceptionHandler(DataIntegrityViolationException.class)
//    public String handleDataIntegrity(DataIntegrityViolationException ex, RedirectAttributes redirectAttributes) {
//        redirectAttributes.addFlashAttribute("error",
//                "No se puede completar la operación. El registro tiene información asociada o está duplicado.");
//        return "redirect:/";
//    }
//
//    @ExceptionHandler(Exception.class)
//    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
//    public String handleGeneral(Exception ex, Model model) {
//        model.addAttribute("mensaje", "Ocurrió un error inesperado. Por favor intente más tarde.");
//        return "error/500";
//    }
//}
