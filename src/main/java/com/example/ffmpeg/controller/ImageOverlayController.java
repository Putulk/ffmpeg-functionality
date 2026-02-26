package com.example.ffmpeg.controller;

import com.example.ffmpeg.domain.OverlayRequest;
import com.example.ffmpeg.service.ImageOverlayService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/image")
public class ImageOverlayController{
    @Autowired
    private ImageOverlayService imageOverlayService;

    @PostMapping("")
    public String overlayImage(OverlayRequest overlayRequest) throws Exception{
        return imageOverlayService.generateOverlayImage(overlayRequest);
    }
}
