package com.movie.cms.service;

import com.movie.cms.entity.MediaFile;
import com.movie.cms.repository.MediaFileRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import ws.schild.jave.Encoder;
import ws.schild.jave.MultimediaObject;
import ws.schild.jave.encode.AudioAttributes;
import ws.schild.jave.encode.EncodingAttributes;
import ws.schild.jave.encode.VideoAttributes;
import ws.schild.jave.info.MultimediaInfo;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

@Service
public class VideoProcessService {

    @Autowired
    private MediaFileRepository mediaFileRepository;

    @Autowired
    private StorageService storageService;

    @Value("${storage.local.path:./uploads}")
    private String storagePath;

    @Value("${video.screenshot-count:5}")
    private int screenshotCount;

    /**
     * 异步处理视频
     */
    @Async
    public void processVideoAsync(Long mediaFileId, String videoPath) {
        MediaFile mediaFile = mediaFileRepository.findById(mediaFileId).orElse(null);
        if (mediaFile == null) return;

        try {
            mediaFile.setProcessStatus(MediaFile.ProcessStatus.PROCESSING);
            mediaFileRepository.save(mediaFile);

            File videoFile = new File(storagePath, videoPath);
            MultimediaObject multimediaObject = new MultimediaObject(videoFile);
            MultimediaInfo info = multimediaObject.getInfo();

            // 获取视频信息
            mediaFile.setDuration(info.getDuration() / 1000);
            if (info.getVideo() != null) {
                mediaFile.setWidth(info.getVideo().getSize().getWidth());
                mediaFile.setHeight(info.getVideo().getSize().getHeight());
            }

            // 生成缩略图
            String thumbnailPath = generateThumbnail(videoFile, videoPath);
            mediaFile.setThumbnailUrl(storageService.getUrl(thumbnailPath));

            mediaFile.setProcessStatus(MediaFile.ProcessStatus.COMPLETED);
            mediaFileRepository.save(mediaFile);

        } catch (Exception e) {
            mediaFile.setProcessStatus(MediaFile.ProcessStatus.FAILED);
            mediaFileRepository.save(mediaFile);
            e.printStackTrace();
        }
    }

    /**
     * 生成视频缩略图
     */
    private String generateThumbnail(File videoFile, String videoPath) throws Exception {
        String thumbnailPath = videoPath.replaceAll("\\.[^.]+$", "_thumb.jpg");
        File thumbnailFile = new File(storagePath, thumbnailPath);
        thumbnailFile.getParentFile().mkdirs();

        // 使用JAVE生成截图
        MultimediaObject multimediaObject = new MultimediaObject(videoFile);
        MultimediaInfo info = multimediaObject.getInfo();
        long duration = info.getDuration();

        // 截取视频中间位置的帧
        VideoAttributes videoAttributes = new VideoAttributes();
        videoAttributes.setCodec("mjpeg");
        videoAttributes.setSize(new ws.schild.jave.info.VideoSize(320, 180));

        EncodingAttributes attrs = new EncodingAttributes();
        attrs.setOutputFormat("image2");
        attrs.setVideoAttributes(videoAttributes);
        attrs.setDuration(0.001f);
        attrs.setOffset((float) (duration / 2000));

        Encoder encoder = new Encoder();
        encoder.encode(multimediaObject, thumbnailFile, attrs);

        return thumbnailPath;
    }

    /**
     * 生成多张截图
     */
    public List<String> generateScreenshots(File videoFile, String basePath) throws Exception {
        List<String> screenshots = new ArrayList<>();
        MultimediaObject multimediaObject = new MultimediaObject(videoFile);
        MultimediaInfo info = multimediaObject.getInfo();
        long duration = info.getDuration();

        for (int i = 0; i < screenshotCount; i++) {
            float offset = (float) (duration * (i + 1) / (screenshotCount + 1)) / 1000;
            String screenshotPath = basePath.replaceAll("\\.[^.]+$", "_screenshot_" + i + ".jpg");
            File screenshotFile = new File(storagePath, screenshotPath);

            VideoAttributes videoAttributes = new VideoAttributes();
            videoAttributes.setCodec("mjpeg");

            EncodingAttributes attrs = new EncodingAttributes();
            attrs.setOutputFormat("image2");
            attrs.setVideoAttributes(videoAttributes);
            attrs.setDuration(0.001f);
            attrs.setOffset(offset);

            Encoder encoder = new Encoder();
            encoder.encode(multimediaObject, screenshotFile, attrs);
            screenshots.add(screenshotPath);
        }

        return screenshots;
    }

    /**
     * 视频转码
     */
    @Async
    public void transcodeVideo(File source, File target, String format) throws Exception {
        AudioAttributes audio = new AudioAttributes();
        audio.setCodec("aac");
        audio.setBitRate(128000);
        audio.setChannels(2);
        audio.setSamplingRate(44100);

        VideoAttributes video = new VideoAttributes();
        video.setCodec("h264");
        video.setBitRate(1000000);
        video.setFrameRate(30);

        EncodingAttributes attrs = new EncodingAttributes();
        attrs.setOutputFormat(format);
        attrs.setAudioAttributes(audio);
        attrs.setVideoAttributes(video);

        Encoder encoder = new Encoder();
        encoder.encode(new MultimediaObject(source), target, attrs);
    }

    /**
     * 获取视频信息
     */
    public MultimediaInfo getVideoInfo(File videoFile) throws Exception {
        MultimediaObject multimediaObject = new MultimediaObject(videoFile);
        return multimediaObject.getInfo();
    }
}
