const express = require('express');
const { findSlice } = require('../services/vueParser');

const router = express.Router();

router.post('/vue', async (req, res, next) => {
    try {
        const { projectPath, keyword } = req.body;

        if (!projectPath || typeof projectPath !== 'string') {
            return res.status(400).json({ status: 'error', message: 'projectPath is required' });
        }
        if (!keyword || typeof keyword !== 'string') {
            return res.status(400).json({ status: 'error', message: 'keyword is required' });
        }

        const targetSlice = await findSlice(projectPath, keyword);

        res.json({
            status: targetSlice ? 'success' : 'not_found',
            data: targetSlice
        });
    } catch (err) {
        next(err);
    }
});

module.exports = router;
