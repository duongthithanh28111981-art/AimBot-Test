package com.freddy.aimbot

import android.graphics.Bitmap
import android.graphics.PointF
import org.opencv.android.Utils
import org.opencv.core.*
import org.opencv.imgproc.Imgproc
import kotlin.math.sqrt

object AimEngine {
    const val TARGET_PACKAGE = "com.garena.ffvn"
    
    var enabled = false
    var smooth = 0.35f
    var fovRadius = 400f
    
    fun processFrame(bmp: Bitmap, currentAppPackage: String?): Boolean {
        if (!enabled || AimService.instance == null) return false
        if (currentAppPackage != TARGET_PACKAGE) return false

        val mat = Mat()
        Utils.bitmapToMat(bmp, mat)
        val hsv = Mat()
        Imgproc.cvtColor(mat, hsv, Imgproc.COLOR_RGB2HSV)

        val mask = Mat()
        Core.inRange(hsv, Scalar(0.0, 150.0, 100.0), Scalar(10.0, 255.0, 255.0), mask)
        val mask2 = Mat()
        Core.inRange(hsv, Scalar(170.0, 150.0, 100.0), Scalar(180.0, 255.0, 255.0), mask2)
        Core.bitwise_or(mask, mask2, mask)

        val contours = ArrayList<MatOfPoint>()
        Imgproc.findContours(mask, contours, Mat(), Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_SIMPLE)

        val cx = bmp.width / 2f
        val cy = bmp.height / 2f
        var bestTarget: PointF? = null
        var bestDist = Float.MAX_VALUE

        for (c in contours) {
            val area = Imgproc.contourArea(c)
            if (area < 100) continue
            val rect = Imgproc.boundingRect(c)
            val ratio = rect.width.toFloat() / rect.height
            if (ratio < 2f || ratio > 8f) continue

            val centerX = rect.x + rect.width / 2f
            val centerY = rect.y + rect.height / 2f + 60f
            val dist = sqrt((centerX - cx) * (centerX - cx) + (centerY - cy) * (centerY - cy))

            if (dist < fovRadius && dist < bestDist) {
                bestDist = dist
                bestTarget = PointF(centerX, centerY)
            }
        }

        mat.release(); hsv.release(); mask.release(); mask2.release()

        if (bestTarget != null) {
            val dx = (bestTarget.x - cx) * smooth
            val dy = (bestTarget.y - cy) * smooth
            if (dx * dx + dy * dy > 25) {
                AimService.instance?.swipe(cx, cy, cx + dx, cy + dy, 15)
            }
            return true
        }
        return false
    }
}
